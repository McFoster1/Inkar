<p align="center">
  <img src="docs/icon.png" width="128" alt="Inkar app icon">
</p>

<h1 align="center">Inkar</h1>

<p align="center">
  <b>A private writing workspace for authors.</b> Projects, chapters, daily goals and writing insights, all kept on your own device.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" alt="Platform: Android">
  <img src="https://img.shields.io/badge/built_with-Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Built with Kotlin">
  <img src="https://img.shields.io/badge/account-not_needed-2563EB" alt="No account needed">
  <img src="https://img.shields.io/badge/license-GPL--3.0-blue" alt="License: GPL-3.0">
</p>

> **Inkar is the main app**, written in Kotlin with Jetpack Compose. New ideas can be tried in **Inkar Beta** first. The two install side by side and use the same backup file, so you can move your writing between them.

---

## ✨ Features

### ✍️ Writing
- **Projects and chapters:** covers, genres, statuses, synopses and notes.
- **A comfortable editor:** bold, italic, lists, undo and redo, five fonts and live word and character counts.
- **Focus and view modes:** clear the screen while you write, or read a chapter back without editing it.
- **Export:** save a chapter as `.txt`, or export a whole project.

### 📊 Insights
- **Daily and weekly goals** with circular progress.
- **Writing heatmap**, streaks, charts and weekday patterns.
- **15 author levels** based on the total words you have written.

### 🎨 Appearance
- System, light and dark themes.
- Any accent colour, including a custom colour wheel.
- Solid, gradient, dotted or OLED backgrounds.
- Switches for glass effects and animations.
- A floating navigation bar that shrinks as you scroll.

### 🧩 Home screen widgets
- **Summary:** your streak or today's words.
- **Heatmap:** your recent writing at a glance.

### 🔒 Private by design
No account, no ads and no tracking. Your writing stays on your device. The internet is only needed for things like checking for updates and opening links.

<details>
<summary><b>Author levels</b></summary>

Aspiring Writer → Novice Scribe → Budding Author → Apprentice Wordsmith → Emerging Author → Dedicated Scribe → Story Weaver → Skilled Wordsmith → Accomplished Author → Master Storyteller → Expert Scribe → Grand Wordsmith → Story Architect → Veteran Author → Master Wordsmith

</details>

## 📲 Install (Android)

1. Open the [**Releases**](https://github.com/McFoster1/Inkar/releases) page and download the latest `Inkar-vX.Y.Z.apk`.
2. Open the file. If Android asks, allow installing from this source.
3. Tap **Install**. Android 8.0 or newer is needed.

To update, install the newer APK over the old one. Your projects and settings are kept.

## 💾 Your data and backups

Uninstalling an app or losing your phone also loses its data. Go to **Settings → Data → Export backup** regularly and keep the file somewhere safe. To restore it, use **Import backup**. Your profile photo is not included in backups.

## 🧱 Under the hood

Built with Kotlin and Jetpack Compose, and packaged by GitHub Actions.

<details>
<summary><b>Project layout</b></summary>

```
app/src/main/java/   Kotlin source
app/src/main/res/    icons, fonts and widget layouts
.github/workflows/   release build
docs/                README images
```

</details>

## 📄 License

Inkar is free software under the [GNU GPL v3.0](LICENSE). You can use, study, change and share it, as long as any version you share stays open under the same licence.

## 🙏 Credits

- **Based on [Streak](https://github.com/InlitX/streak) by InlitX**, whose design inspired the interface and whose flame artwork is used in the widgets. See the [additional terms](STREAK_ADDITIONAL_TERMS.md).
- Icons include designs from [Lucide](https://lucide.dev). See [third-party notices](THIRD_PARTY_NOTICES.md).
- Fonts: Google Sans Rounded, Lora, Merriweather, Open Sans and Noticia Text.

<p align="center">Made by McFoster</p>
