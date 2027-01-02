package com.mcfoster.inkar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.text.Editable
import android.text.InputType
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.LeadingMarginSpan
import android.text.style.LineHeightSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.concurrent.thread
import kotlin.math.roundToInt

/** Lets the activity save an open chapter when the app goes to the background. */
object EditorHooks {
    var flush: (() -> Unit)? = null
}

// ======================= fonts =======================

val EDITOR_FONTS = listOf("lora" to "Lora", "merri" to "Merriweather", "opens" to "Open Sans", "noticia" to "Noticia Text", "system" to "System")

private fun family(prefix: String) = FontFamily(
    Font(resFor(prefix, "regular"), FontWeight.Normal, FontStyle.Normal),
    Font(resFor(prefix, "bold"), FontWeight.Bold, FontStyle.Normal),
    Font(resFor(prefix, "italic"), FontWeight.Normal, FontStyle.Italic),
    Font(resFor(prefix, "bold_italic"), FontWeight.Bold, FontStyle.Italic),
)

private fun resFor(prefix: String, style: String): Int = when ("${prefix}_$style") {
    "lora_regular" -> R.font.lora_regular
    "lora_bold" -> R.font.lora_bold
    "lora_italic" -> R.font.lora_italic
    "lora_bold_italic" -> R.font.lora_bold_italic
    "merriweather_regular" -> R.font.merriweather_regular
    "merriweather_bold" -> R.font.merriweather_bold
    "merriweather_italic" -> R.font.merriweather_italic
    "merriweather_bold_italic" -> R.font.merriweather_bold_italic
    "opensans_regular" -> R.font.opensans_regular
    "opensans_bold" -> R.font.opensans_bold
    "opensans_italic" -> R.font.opensans_italic
    "opensans_bold_italic" -> R.font.opensans_bold_italic
    "noticia_regular" -> R.font.noticia_regular
    "noticia_bold" -> R.font.noticia_bold
    "noticia_italic" -> R.font.noticia_italic
    else -> R.font.noticia_bold_italic
}

private val LORA by lazy { family("lora") }
private val MERRI by lazy { family("merriweather") }
private val OPENS by lazy { family("opensans") }
private val NOTICIA by lazy { family("noticia") }

fun editorFamily(key: String): FontFamily = when (key) {
    "merri" -> MERRI
    "opens" -> OPENS
    "noticia" -> NOTICIA
    "system" -> FontFamily.Default
    else -> LORA
}

// ======================= HTML <-> text with bold/italic =======================

private const val BOLD = 1
private const val ITALIC = 2

/** Turns chapter HTML (as the HTML app stores it) into plain text plus a bold/italic flag per character. */
fun parseHtml(html: String): Pair<String, ByteArray> {
    val sb = StringBuilder()
    val st = ArrayList<Byte>()
    var bold = 0
    var ital = 0
    var listLine = false
    fun put(ch: Char) {
        sb.append(ch)
        val lf = if (listLine) LIST else 0
        val f = if (ch == '\n') lf else ((if (bold > 0) BOLD else 0) or (if (ital > 0) ITALIC else 0) or lf)
        st.add(f.toByte())
    }
    fun newlineIfNeeded() {
        if (sb.isNotEmpty() && sb[sb.length - 1] != '\n') put('\n')
    }
    var i = 0
    while (i < html.length) {
        val c = html[i]
        if (c == '<') {
            if (html.startsWith("<!--", i)) {
                val e = html.indexOf("-->", i)
                i = if (e < 0) html.length else e + 3
                continue
            }
            val end = html.indexOf('>', i)
            if (end < 0) break
            val raw = html.substring(i + 1, end)
            i = end + 1
            val closing = raw.startsWith("/")
            val name = raw.trimStart('/').takeWhile { it.isLetterOrDigit() }.lowercase()
            when (name) {
                "b", "strong" -> bold = maxOf(0, bold + if (closing) -1 else 1)
                "i", "em" -> ital = maxOf(0, ital + if (closing) -1 else 1)
                "br" -> put('\n')
                "li" -> if (!closing) {
                    newlineIfNeeded()
                    listLine = true
                }
                "ul", "ol" -> if (!closing) newlineIfNeeded()
                "div", "p", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote" -> if (!closing) {
                    newlineIfNeeded()
                    listLine = false
                }
            }
        } else if (c == '&') {
            val semi = html.indexOf(';', i)
            if (semi in (i + 2)..(i + 9)) {
                val ent = html.substring(i + 1, semi)
                val ch: String? = when {
                    ent == "amp" -> "&"
                    ent == "lt" -> "<"
                    ent == "gt" -> ">"
                    ent == "quot" -> "\""
                    ent == "apos" || ent == "#39" -> "'"
                    ent == "nbsp" -> " "
                    ent.startsWith("#x") || ent.startsWith("#X") -> ent.substring(2).toIntOrNull(16)?.let { String(Character.toChars(it)) }
                    ent.startsWith("#") -> ent.substring(1).toIntOrNull()?.let { String(Character.toChars(it)) }
                    else -> null
                }
                if (ch != null) {
                    for (x in ch) put(x)
                    i = semi + 1
                    continue
                }
            }
            put('&')
            i++
        } else {
            if (c != '\r') put(c)
            i++
        }
    }
    return sb.toString() to ByteArray(st.size) { st[it] }
}

fun plainText(text: String): Pair<String, ByteArray> {
    val t = text.replace("\r\n", "\n").replace('\r', '\n')
    return t to ByteArray(t.length)
}

private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

private fun lineHtml(text: String, styles: ByteArray, from: Int, to: Int): String {
    if (from >= to) return ""
    val out = StringBuilder()
    var i = from
    while (i < to) {
        val v = styles[i].toInt() and 3
        var j = i + 1
        while (j < to && (styles[j].toInt() and 3) == v) j++
        val seg = esc(text.substring(i, j))
        val isBold = (v and BOLD) != 0
        val isItal = (v and ITALIC) != 0
        if (isBold) out.append("<b>")
        if (isItal) out.append("<i>")
        out.append(seg)
        if (isItal) out.append("</i>")
        if (isBold) out.append("</b>")
        i = j
    }
    return out.toString()
}

/** Writes the HTML structure the HTML app produces itself: first line bare, later lines as divs, lists as ul/li. */
fun toHtml(text: String, styles: ByteArray): String {
    val out = StringBuilder()
    var start = 0
    var first = true
    var inList = false
    val firstEmptyWithMore = text.startsWith("\n")
    while (true) {
        val nl = text.indexOf('\n', start)
        val end = if (nl < 0) text.length else nl
        val line = lineHtml(text, styles, start, end)
        val isList = if (end > start) {
            start < styles.size && (styles[start].toInt() and LIST) != 0
        } else {
            end < text.length && end < styles.size && (styles[end].toInt() and LIST) != 0
        }
        if (isList) {
            if (!inList) {
                out.append("<ul>")
                inList = true
            }
            out.append("<li>").append(if (line.isEmpty()) "<br>" else line).append("</li>")
        } else {
            if (inList) {
                out.append("</ul>")
                inList = false
            }
            if (first && !firstEmptyWithMore) {
                out.append(line)
            } else {
                out.append("<div>").append(if (line.isEmpty()) "<br>" else line).append("</div>")
            }
        }
        first = false
        if (nl < 0) break
        start = nl + 1
    }
    if (inList) out.append("</ul>")
    return out.toString()
}

// ======================= android typefaces (families defined in res/font) =======================

private val typefaces = HashMap<String, Typeface>()

private fun androidTypeface(ctx: Context, key: String): Typeface {
    typefaces[key]?.let { return it }
    val tf: Typeface = try {
        when (key) {
            "merri" -> ctx.resources.getFont(R.font.font_merriweather)
            "opens" -> ctx.resources.getFont(R.font.font_opensans)
            "noticia" -> ctx.resources.getFont(R.font.font_noticia)
            "system" -> Typeface.DEFAULT
            else -> ctx.resources.getFont(R.font.font_lora)
        }
    } catch (e: Exception) {
        Typeface.DEFAULT
    }
    typefaces[key] = tf
    return tf
}

// ======================= layout: tight line height + small gap after each paragraph =======================

/** Comfortable but compact line height, as a multiple of the font size. */
private const val LINE_HEIGHT_EM = 1.4f

/** Default paragraph gap, in lines: 1.0 leaves one full empty line between paragraphs. */
const val DEFAULT_GAP_LINES = 1.0f

/**
 * One span for the whole text. It sets the line height and adds a small gap under the last line of every
 * paragraph. It only changes how lines are drawn: the stored text still has a single line break.
 */
private class WriterLineSpan(var lineHeightPx: Int, var gapPx: Int) : LineHeightSpan {
    override fun chooseHeight(text: CharSequence, start: Int, end: Int, spanstartv: Int, lineHeight: Int, fm: Paint.FontMetricsInt) {
        val current = fm.descent - fm.ascent
        val target = maxOf(lineHeightPx, current)
        val diff = target - current
        fm.ascent -= diff / 2
        fm.descent += diff - diff / 2
        if (end > start && end <= text.length && text[end - 1] == '\n') fm.descent += gapPx
        fm.top = fm.ascent
        fm.bottom = fm.descent
    }
}

/** EditText that pastes as plain text and reports selection changes. */
class WriterEditText(ctx: Context) : EditText(ctx) {
    var onSel: ((Int, Int) -> Unit)? = null

    private val fadePaint = android.graphics.Paint().apply {
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
    }

    /** Fades the bottom edge only while there is more text below it. */
    override fun onDraw(canvas: android.graphics.Canvas) {
        val below = (layout?.height ?: 0) + totalPaddingTop + totalPaddingBottom - height - scrollY
        val fade = minOf(56f * resources.displayMetrics.density, below.toFloat())
        if (fade <= 0f) {
            super.onDraw(canvas)
            return
        }
        val bottom = (scrollY + height).toFloat()
        val saved = canvas.saveLayer(0f, scrollY.toFloat(), width.toFloat(), bottom, null)
        super.onDraw(canvas)
        fadePaint.shader = android.graphics.LinearGradient(
            0f, bottom - fade, 0f, bottom,
            android.graphics.Color.BLACK, android.graphics.Color.TRANSPARENT, android.graphics.Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, bottom - fade, width.toFloat(), bottom, fadePaint)
        canvas.restoreToCount(saved)
    }
    private val scroller = android.widget.OverScroller(ctx)
    private var tracker: android.view.VelocityTracker? = null

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
            scroller.forceFinished(true)
            tracker?.recycle()
            tracker = android.view.VelocityTracker.obtain()
        }
        tracker?.addMovement(event)
        val handled = super.onTouchEvent(event)
        if (event.actionMasked == android.view.MotionEvent.ACTION_UP) {
            tracker?.computeCurrentVelocity(1000)
            val v = tracker?.yVelocity ?: 0f
            val max = (layout?.height ?: 0) + totalPaddingTop + totalPaddingBottom - height
            if (max > 0 && kotlin.math.abs(v) > 300f) {
                scroller.fling(0, scrollY, 0, (-v * 1.6f).toInt(), 0, 0, 0, max)
                postInvalidateOnAnimation()
            }
        }
        return handled
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollTo(scrollX, scroller.currY)
            postInvalidateOnAnimation()
        }
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        onSel?.invoke(selStart, selEnd)
    }

    override fun onTextContextMenuItem(id: Int): Boolean =
        if (id == android.R.id.paste) super.onTextContextMenuItem(android.R.id.pasteAsPlainText) else super.onTextContextMenuItem(id)
}

// ======================= bold / italic / list as spans =======================

private const val LIST = 4

/** Marks characters that belong to a bullet-list paragraph (the text itself has no bullet character). */
private class ListMarkSpan

/** Draws one bullet. One per list paragraph, rebuilt from the list marks after every change. */
private class ListBulletSpan(private val indentPx: Int, private val radiusPx: Float) : LeadingMarginSpan {
    override fun getLeadingMargin(first: Boolean): Int = indentPx

    override fun drawLeadingMargin(
        c: Canvas, p: Paint, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int,
        text: CharSequence, start: Int, end: Int, first: Boolean, layout: Layout,
    ) {
        if (!first) return
        val old = p.style
        p.style = Paint.Style.FILL
        val cy = baseline + (p.ascent() + p.descent()) / 2f
        c.drawCircle(x + dir * (indentPx * 0.35f), cy, radiusPx, p)
        p.style = old
    }
}

private fun bitsOf(style: Int): Int = when (style) {
    Typeface.BOLD -> BOLD
    Typeface.ITALIC -> ITALIC
    Typeface.BOLD_ITALIC -> BOLD or ITALIC
    else -> 0
}

private fun spanBits(sp: Any): Int = when (sp) {
    is StyleSpan -> bitsOf(sp.style)
    is ListMarkSpan -> LIST
    else -> 0
}

private fun markSpans(e: Spanned, a: Int, b: Int): List<Any> {
    val out = ArrayList<Any>()
    for (sp in e.getSpans(a, b, StyleSpan::class.java)) out.add(sp)
    for (sp in e.getSpans(a, b, ListMarkSpan::class.java)) out.add(sp)
    return out
}

/** One flag byte (bold = 1, italic = 2, list = 4) per character, read from the text's spans. */
private fun flagsOf(e: Spanned): ByteArray {
    val f = ByteArray(e.length)
    for (sp in markSpans(e, 0, e.length)) {
        val a = e.getSpanStart(sp)
        val b = e.getSpanEnd(sp)
        if (a < 0 || b <= a) continue
        val bits = spanBits(sp)
        for (k in a until b) f[k] = (f[k].toInt() or bits).toByte()
    }
    return f
}

private fun flagAtChar(e: Spanned, idx: Int): Int {
    if (idx < 0 || idx >= e.length) return 0
    var f = 0
    for (sp in markSpans(e, idx, idx + 1)) f = f or spanBits(sp)
    return f
}

private fun addRuns(e: Editable, base: Int, fl: IntArray) {
    for (bit in intArrayOf(BOLD, ITALIC, LIST)) {
        var i = 0
        while (i < fl.size) {
            if ((fl[i] and bit) == 0) {
                i++
                continue
            }
            var j = i + 1
            while (j < fl.size && (fl[j] and bit) != 0) j++
            val span: Any = when (bit) {
                BOLD -> StyleSpan(Typeface.BOLD)
                ITALIC -> StyleSpan(Typeface.ITALIC)
                else -> ListMarkSpan()
            }
            e.setSpan(span, base + i, base + j, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
            i = j
        }
    }
}

/** Changes the flags of every character in [a, b) and rebuilds the spans that touch that range. */
private fun modifyFlags(e: Editable, a: Int, b: Int, f: (Int) -> Int) {
    if (b <= a) return
    val spans = markSpans(e, a, b)
    var lo = a
    var hi = b
    for (sp in spans) {
        lo = minOf(lo, e.getSpanStart(sp))
        hi = maxOf(hi, e.getSpanEnd(sp))
    }
    val fl = IntArray(hi - lo)
    for (sp in spans) {
        val s = e.getSpanStart(sp)
        val en = e.getSpanEnd(sp)
        val bits = spanBits(sp)
        for (k in s until en) fl[k - lo] = fl[k - lo] or bits
    }
    for (sp in spans) e.removeSpan(sp)
    for (k in a until b) fl[k - lo] = f(fl[k - lo])
    addRuns(e, lo, fl)
}

private fun buildSpannable(text: String, flags: ByteArray): SpannableStringBuilder {
    val sb = SpannableStringBuilder(text)
    val n = minOf(text.length, flags.size)
    addRuns(sb, 0, IntArray(n) { flags[it].toInt() })
    return sb
}

private class Snap(val text: String, val flags: ByteArray, val a: Int, val b: Int)

// ======================= controller: owns the EditText, undo/redo and style state =======================

class WriterController(private val initialText: String, private val initialFlags: ByteArray) {
    var view: WriterEditText? = null
        private set
    var dirty by mutableIntStateOf(0)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set
    var activeFlags by mutableIntStateOf(0)
        private set

    private var pending: Int? = null
    private var suppress = false
    private var changing = false
    private var lastStart = 0
    private var lastCount = 0
    private var lastEdit = 0L
    private var lookKey = ""
    private var density = 1f
    private var viewingApplied: Boolean? = null
    private val lineSpan = WriterLineSpan(1, 0)
    private val undoStack = ArrayDeque<Snap>()
    private val redoStack = ArrayDeque<Snap>()

    private val watcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
            if (suppress) return
            changing = true
            val now = SystemClock.uptimeMillis()
            if (undoStack.isEmpty() || now - lastEdit > 900L) pushSnap()
            lastEdit = now
            if (redoStack.isNotEmpty()) redoStack.clear()
            syncUndoState()
        }

        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
            if (suppress) return
            lastStart = start
            lastCount = count
        }

        override fun afterTextChanged(e: Editable) {
            if (suppress) return
            val p = pending
            if (p != null && lastCount > 0) {
                val a = lastStart.coerceIn(0, e.length)
                val b = (lastStart + lastCount).coerceIn(a, e.length)
                modifyFlags(e, a, b) { p }
            }
            if (p == null && lastCount > 0) {
                // Text typed at the start of an existing paragraph takes that paragraph's list state,
                // not the state of the paragraph above it.
                val a = lastStart.coerceIn(0, e.length)
                val b = (lastStart + lastCount).coerceIn(a, e.length)
                if ((a == 0 || e[a - 1] == '\n') && b < e.length) {
                    val want = flagAtChar(e, b) and LIST
                    modifyFlags(e, a, b) { old -> (old and LIST.inv()) or want }
                }
            }
            pending = null
            ensureLineSpan(e)
            if (hasListWork(e)) syncBullets(e)
            changing = false
            dirty++
            refreshActive()
        }
    }

    fun recount() { dirty++ }

    private fun hasListWork(e: Editable): Boolean =
        e.getSpans(0, e.length, ListMarkSpan::class.java).isNotEmpty() ||
            e.getSpans(0, e.length, ListBulletSpan::class.java).isNotEmpty()

    /** Rebuilds the bullet of every list paragraph from the list marks. */
    private fun syncBullets(e: Editable) {
        for (sp in e.getSpans(0, e.length, ListBulletSpan::class.java)) e.removeSpan(sp)
        val n = e.length
        if (n == 0) return
        val s = e.toString()
        val indent = (24 * density).roundToInt()
        val radius = 3f * density
        var ps = 0
        while (ps < n) {
            val nl = s.indexOf('\n', ps)
            val pe = if (nl < 0) n else nl + 1
            if ((flagAtChar(e, ps) and LIST) != 0) e.setSpan(ListBulletSpan(indent, radius), ps, pe, Spanned.SPAN_PARAGRAPH)
            ps = pe
        }
    }

    fun attach(v: WriterEditText) {
        view = v
        density = v.resources.displayMetrics.density
        v.onSel = { _, _ ->
            if (!changing) pending = null
            refreshActive()
        }
        suppress = true
        v.setText(buildSpannable(initialText, initialFlags), TextView.BufferType.EDITABLE)
        suppress = false
        v.addTextChangedListener(watcher)
        ensureLineSpan(v.text)
        syncBullets(v.text)
    }

    private fun ensureLineSpan(e: Editable) {
        val st = e.getSpanStart(lineSpan)
        val en = e.getSpanEnd(lineSpan)
        if (st != 0 || en != e.length) {
            e.removeSpan(lineSpan)
            e.setSpan(lineSpan, 0, e.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        }
    }

    /** Applies font, size, colours and the line-height span. Cheap when nothing changed. */
    fun applyLook(v: WriterEditText, fontKey: String, sizeSp: Int, gapLines: Float, textColor: Int, hintColor: Int, accent: Int) {
        val key = "$fontKey|$sizeSp|$gapLines|$textColor|$hintColor|$accent"
        if (key == lookKey) return
        lookKey = key
        val density = v.resources.displayMetrics.density
        v.typeface = androidTypeface(v.context, fontKey)
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp.toFloat())
        v.setTextColor(textColor)
        v.setHintTextColor(hintColor)
        v.highlightColor = (accent and 0x00FFFFFF) or (0x5A shl 24)
        if (Build.VERSION.SDK_INT >= 29) {
            val d = GradientDrawable()
            d.setColor(accent)
            d.setSize(maxOf(2, (2 * density).roundToInt()), -1)
            v.textCursorDrawable = d
        }
        val px = v.textSize
        lineSpan.lineHeightPx = (px * LINE_HEIGHT_EM).roundToInt()
        lineSpan.gapPx = (lineSpan.lineHeightPx * gapLines).roundToInt()
        val e = v.text
        e.removeSpan(lineSpan)
        e.setSpan(lineSpan, 0, e.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        v.setPadding(0, 0, 0, 0)
        // The text box only rebuilds its lines when text, size or font metrics change. Flipping this setting
        // twice forces a rebuild so a new paragraph gap shows immediately, without typing a letter.
        v.setIncludeFontPadding(true)
        v.setIncludeFontPadding(false)
        v.invalidate()
    }

    /** Edit mode lets you type; view mode only lets you read and scroll. */
    fun setViewing(v: WriterEditText, viewing: Boolean) {
        if (viewingApplied == viewing) return
        viewingApplied = viewing
        if (viewing) {
            v.clearFocus()
            (v.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(v.windowToken, 0)
            v.isFocusable = false
            v.isFocusableInTouchMode = false
            v.isCursorVisible = false
        } else {
            v.isFocusable = true
            v.isFocusableInTouchMode = true
            v.isCursorVisible = true
        }
    }

    fun focusAndShowKeyboard() {
        val v = view ?: return
        v.requestFocus()
        (v.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(v, InputMethodManager.SHOW_IMPLICIT)
    }

    fun text(): String = view?.text?.toString() ?: ""

    fun flagsNow(): ByteArray = view?.text?.let { flagsOf(it) } ?: ByteArray(0)

    fun isBlank(): Boolean = text().isBlank()

    // ----- style toggles -----

    fun toggle(flag: Int) {
        val v = view ?: return
        val e = v.text
        val a = minOf(v.selectionStart, v.selectionEnd)
        val b = maxOf(v.selectionStart, v.selectionEnd)
        if (a < 0) return
        if (a == b) {
            val before = if (a > 0) flagAtChar(e, a - 1) else flagAtChar(e, 0)
            pending = (pending ?: before) xor flag
            refreshActive()
            return
        }
        pushSnap()
        lastEdit = SystemClock.uptimeMillis()
        redoStack.clear()
        syncUndoState()
        val fl = flagsOf(e)
        var all = true
        for (k in a until b) {
            if (e[k] != '\n' && (fl[k].toInt() and flag) == 0) {
                all = false
                break
            }
        }
        modifyFlags(e, a, b) { old -> if (all) old and flag.inv() else old or flag }
        dirty++
        refreshActive()
    }

    /** Turns the paragraphs under the selection into a bullet list, or back into plain paragraphs. */
    fun toggleList() {
        val v = view ?: return
        val e = v.text
        val s = e.toString()
        val n = s.length
        val a = minOf(v.selectionStart, v.selectionEnd)
        val b = maxOf(v.selectionStart, v.selectionEnd)
        if (a < 0) return
        val ps = if (a == 0) 0 else s.lastIndexOf('\n', a - 1) + 1
        val probe = if (b > a && b > 0 && s[b - 1] == '\n') b - 1 else b
        val nlAfter = s.indexOf('\n', probe)
        val pe = if (nlAfter < 0) n else nlAfter + 1
        if (pe <= ps) {
            // Empty last line: nothing to mark yet, so the next typed text decides.
            val base = if (a > 0) flagAtChar(e, a - 1) else 0
            pending = (pending ?: base) xor LIST
            refreshActive()
            return
        }
        var all = true
        var q = ps
        while (q < pe) {
            if ((flagAtChar(e, q) and LIST) == 0) {
                all = false
                break
            }
            val nl = s.indexOf('\n', q)
            q = if (nl < 0) n else nl + 1
        }
        pushSnap()
        lastEdit = SystemClock.uptimeMillis()
        redoStack.clear()
        syncUndoState()
        modifyFlags(e, ps, pe) { old -> if (all) old and LIST.inv() else old or LIST }
        syncBullets(e)
        dirty++
        refreshActive()
    }

    private fun refreshActive() {
        val v = view ?: return
        val e = v.text
        val a = minOf(v.selectionStart, v.selectionEnd)
        activeFlags = pending ?: when {
            a < 0 -> 0
            v.selectionStart != v.selectionEnd -> flagAtChar(e, a)
            a > 0 -> flagAtChar(e, a - 1)
            else -> flagAtChar(e, 0)
        }
    }

    // ----- undo / redo -----

    private fun snapshot(): Snap? {
        val v = view ?: return null
        val e = v.text
        return Snap(e.toString(), flagsOf(e), maxOf(0, v.selectionStart), maxOf(0, v.selectionEnd))
    }

    private fun pushSnap() {
        val s = snapshot() ?: return
        undoStack.addLast(s)
        if (undoStack.size > 200) undoStack.removeFirst()
    }

    private fun syncUndoState() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    private fun restore(s: Snap) {
        val v = view ?: return
        val e = v.text
        suppress = true
        for (sp in markSpans(e, 0, e.length)) e.removeSpan(sp)
        for (sp in e.getSpans(0, e.length, ListBulletSpan::class.java)) e.removeSpan(sp)
        e.removeSpan(lineSpan)
        e.replace(0, e.length, buildSpannable(s.text, s.flags))
        ensureLineSpan(e)
        syncBullets(e)
        val n = e.length
        v.setSelection(s.a.coerceIn(0, n), s.b.coerceIn(0, n))
        suppress = false
        changing = false
        pending = null
        dirty++
        refreshActive()
    }

    fun undo() {
        val s = undoStack.removeLastOrNull() ?: return
        snapshot()?.let { redoStack.addLast(it) }
        restore(s)
        lastEdit = 0L
        syncUndoState()
    }

    fun redo() {
        val s = redoStack.removeLastOrNull() ?: return
        snapshot()?.let { undoStack.addLast(it) }
        restore(s)
        lastEdit = 0L
        syncUndoState()
    }
}

// ======================= screen =======================

@Composable
fun EditorScreen(repo: Repo, sid: String, cid: String, viewing: Boolean, onViewing: (Boolean) -> Unit, onBack: () -> Unit) {
    val chapter = remember(sid, cid) { repo.chapterForEdit(sid, cid) }
    if (chapter == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    EditorBody(repo, sid, cid, chapter, viewing, onViewing, onBack)
}

@Composable
private fun EditorBody(
    repo: Repo,
    sid: String,
    cid: String,
    chapter: EditChapter,
    viewing: Boolean,
    onViewing: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    LaunchedEffect(sid, cid) { repo.setLast(sid, cid) }

    val ctl = remember(sid, cid) {
        val (t, st) = if (chapter.html.isNotBlank()) parseHtml(chapter.html) else plainText(chapter.content)
        WriterController(t, st)
    }
    var title by remember(sid, cid) { mutableStateOf(chapter.title) }
    var font by remember { mutableStateOf(repo.editorFontPeek()) }
    var size by remember { mutableStateOf(repo.editorSizePeek()) }
    var gap by remember { mutableStateOf(repo.editorGapPeek()) }
    var status by remember { mutableStateOf("Saved locally") }
    var saved by remember { mutableStateOf(true) }
    var showFp by remember { mutableStateOf(false) }
    var focus by rememberSaveable { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val commit: () -> Unit = {
        if (!saved && ctl.view != null) {
            val text = ctl.text()
            repo.saveChapter(sid, cid, text, toHtml(text, ctl.flagsNow()), title)
            saved = true
            status = "Saved locally · " + LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"))
        }
    }
    val commitNow = rememberUpdatedState(commit)

    LaunchedEffect(ctl.dirty, title) {
        if (ctl.dirty == 0 && title == chapter.title) return@LaunchedEffect
        saved = false
        status = "Saving…"
        delay(700)
        commitNow.value()
    }
    DisposableEffect(Unit) {
        EditorHooks.flush = { commitNow.value() }
        repo.editorOpened()
        onDispose {
            commitNow.value()
            EditorHooks.flush = null
            repo.editorClosed()
        }
    }
    LaunchedEffect(sid, cid) {
        delay(350)
        if (ctl.view != null && ctl.isBlank() && !viewing) ctl.focusAndShowKeyboard()
    }

    val exportPick = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        val p = pendingExport
        pendingExport = null
        if (uri != null && p != null) {
            val bytes = ("\uFEFF" + p.second + "\r\n\r\n" + p.third.replace(Regex("\r?\n"), "\r\n")).toByteArray(Charsets.UTF_8)
            thread {
                val ok = try {
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null
                } catch (e: Exception) {
                    false
                }
                onMain { toast(ctx, if (ok) "Saved" else "Could not save the file") }
            }
        }
    }

    val fam = remember(font) { editorFamily(font) }
    val textColor = InkText.toArgb()
    val hintColor = InkDim.toArgb()
    val accent = InkBlue.toArgb()

    BackHandler(enabled = focus) { focus = false }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        Modifier.widthIn(max = 760.dp).fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (!focus) {
        // header: back, status, view, export
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!viewing) {
                Row(Modifier.weight(1f, fill = false).clickable(onClick = onBack), verticalAlignment = Alignment.CenterVertically) {
                    VecIcon(R.drawable.ic_back, InkMuted, 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Txt("Back to project", 14f, InkMuted, lh = 1.3f)
                }
            }
            Txt(status, 13f, if (saved) InkMuted else InkDim, modifier = Modifier.weight(1f, fill = false).padding(horizontal = 8.dp), lh = 1.3f)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Btn(if (viewing) "Unview" else "View", {
                    showFp = false
                    onViewing(!viewing)
                }, small = true)
                if (!viewing) {
                    Btn(".txt", {
                        val t = title.trim().ifEmpty { "Untitled" }
                        pendingExport = Triple("", t, ctl.text())
                        exportPick.launch(safeName(chapter.storyTitle + " - " + t) + ".txt")
                    }, small = true, icon = R.drawable.ic_dl)
                }
            }
        }

        // title
        BasicTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it.replace("\n", "") },
            readOnly = viewing,
            singleLine = true,
            textStyle = TextStyle(fontFamily = fam, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.26).sp, color = InkText),
            cursorBrush = SolidColor(InkBlue),
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        )

        // toolbar
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!viewing) {
                TbText("B", FontWeight.Bold, FontStyle.Normal, (ctl.activeFlags and BOLD) != 0) { ctl.toggle(BOLD) }
                TbText("I", FontWeight.Normal, FontStyle.Italic, (ctl.activeFlags and ITALIC) != 0) { ctl.toggle(ITALIC) }
                TbText("• List", FontWeight.Normal, FontStyle.Normal, (ctl.activeFlags and LIST) != 0) { ctl.toggleList() }
                TbIcon(R.drawable.ic_undo, ctl.canUndo) { ctl.undo() }
                TbIcon(R.drawable.ic_redo, ctl.canRedo) { ctl.redo() }
            }
            Spacer(Modifier.weight(1f))
            Box {
                TbText("Aa", FontWeight.SemiBold, FontStyle.Normal, showFp) { showFp = !showFp }
                if (showFp) {
                    val off = with(LocalDensity.current) { 46.dp.roundToPx() }
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, off),
                        onDismissRequest = { showFp = false },
                        properties = PopupProperties(focusable = true),
                    ) {
                        FontPanel(font, size, gap, onFont = {
                            font = it
                            repo.setEditorFont(it)
                        }, onSize = { size = it }, onSizeDone = { repo.setEditorSize(size) },
                            onGap = { gap = it }, onGapDone = { repo.setEditorGap(gap) }, onReset = {
                                size = 16
                                gap = DEFAULT_GAP_LINES
                                repo.setEditorSize(16)
                                repo.setEditorGap(DEFAULT_GAP_LINES)
                            })
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(InkBorder))

        }

        // editor: takes all remaining space and scrolls on its own
        AndroidView(
            factory = { c ->
                WriterEditText(c).also { v ->
                    v.background = null
                    v.gravity = Gravity.TOP or Gravity.START
                    v.hint = "Start writing…"
                    v.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
                    v.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
                    v.setIncludeFontPadding(false)
                    v.breakStrategy = Layout.BREAK_STRATEGY_SIMPLE
                    v.hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
                    v.isVerticalScrollBarEnabled = true
                    v.overScrollMode = View.OVER_SCROLL_NEVER
                    ctl.attach(v)
                    v.post { ctl.recount() }
                }
            },
            update = { v ->
                ctl.applyLook(v, font, size, gap, textColor, hintColor, accent)
                ctl.setViewing(v, viewing)
            },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Spacer(Modifier.height(20.dp))

        // footer: live word and character counts
        val counts = remember(ctl.dirty, viewing) {
            val t = ctl.text()
            wc(t) to t.replace("\n", "").length
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Txt("${fmt(counts.first)} words", 13f, InkMuted, lh = 1.3f)
            Txt("${fmt(counts.second)} characters", 13f, InkMuted, lh = 1.3f)
            if (focus || !viewing) {
                Txt(
                    if (focus) "Exit focus" else "Focus", 13f, InkBlue, FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        showFp = false
                        focus = !focus
                    }.padding(horizontal = 4.dp, vertical = 2.dp),
                    lh = 1.3f,
                )
            }
        }
    }
    }
}

@Composable
private fun TbText(label: String, weight: FontWeight, style: FontStyle, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.sizeIn(minWidth = 40.dp, minHeight = 40.dp).clip(RoundedCornerShape(8.dp))
            .background(if (active) InkEl else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (active) InkText else InkMuted, fontSize = 16.sp, fontWeight = weight, fontStyle = style)
    }
}

@Composable
private fun TbIcon(icon: Int, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.sizeIn(minWidth = 40.dp, minHeight = 40.dp).clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { VecIcon(icon, if (enabled) InkMuted else InkDim.copy(alpha = 0.5f), 20.dp) }
}

@Composable
private fun FontPanel(
    font: String,
    size: Int,
    gap: Float,
    onFont: (String) -> Unit,
    onSize: (Int) -> Unit,
    onSizeDone: () -> Unit,
    onGap: (Float) -> Unit,
    onGapDone: () -> Unit,
    onReset: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.width(300.dp).shadow(12.dp, shape).clip(shape).background(InkCard).border(1.dp, InkBorder, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Txt("FONT", 11f, InkDim, FontWeight.SemiBold, spacing = 0.88f)
        for ((key, label) in EDITOR_FONTS) {
            val on = key == font
            Box(
                Modifier.fillMaxWidth().heightIn(min = 38.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (on) InkBlue else Color.Transparent)
                    .clickable { onFont(key) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(label, color = if (on) Color.White else InkText, fontSize = 16.sp, fontFamily = editorFamily(key))
            }
        }
        Spacer(Modifier.height(6.dp))
        Txt("SIZE · $size px", 11f, InkDim, FontWeight.SemiBold, spacing = 0.88f)
        Slider(
            value = size.toFloat(),
            onValueChange = { onSize(it.toInt()) },
            onValueChangeFinished = onSizeDone,
            valueRange = 12f..32f,
            steps = 19,
            colors = SliderDefaults.colors(thumbColor = InkBlue, activeTrackColor = InkBlue, inactiveTrackColor = InkEl),
        )
        Spacer(Modifier.height(6.dp))
        Txt("PARAGRAPH GAP · " + String.format(java.util.Locale.US, "%.1f", gap) + (if (gap == 1.0f) " line" else " lines"), 11f, InkDim, FontWeight.SemiBold, spacing = 0.88f)
        Slider(
            value = gap,
            onValueChange = { onGap((it * 10f).roundToInt() / 10f) },
            onValueChangeFinished = onGapDone,
            valueRange = 0f..1.5f,
            steps = 14,
            colors = SliderDefaults.colors(thumbColor = InkBlue, activeTrackColor = InkBlue, inactiveTrackColor = InkEl),
        )
        Btn("Reset", onReset, small = true)
    }
}
