# VS Code Mobile - Setup & Build Guide

## 🚀 Quick Start

### Prerequisites
- **Android Studio** (Flamingo or later) — [Download](https://developer.android.com/studio)
- **JDK 17** (included with Android Studio)
- **Android SDK** with API Level 34
- **Kotlin 1.9.22** (configured in Gradle)
- **Internet connection** (first launch downloads Monaco Editor from CDN)

### Building the APK

1. **Open the Project**
   ```bash
   # Clone or copy the project
   # Open in Android Studio: File → Open → select vscode-mobile folder
   ```

2. **Sync Gradle**
   - Android Studio will prompt to sync Gradle — click **Sync Now**
   - Wait for all dependencies to download

3. **Build Debug APK**
   ```bash
   # From Android Studio: Build → Build Bundle(s) / APK(s) → Build APK(s)
   # Or from command line:
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`

4. **Build Release APK**
   ```bash
   # From command line:
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`

### Installing on Device

```bash
# Via ADB:
adb install app-debug.apk

# Or transfer the APK to your phone and install directly
```

---

## 📱 Features

### Core Editor
- ✅ **Monaco Editor** — The same editor engine that powers VS Code
- ✅ **Syntax Highlighting** — 50+ languages supported (JS, TS, Python, Java, Kotlin, HTML, CSS, Go, Rust, etc.)
- ✅ **IntelliSense** — Auto-completion for JavaScript, TypeScript, Python, HTML
- ✅ **Code Folding** — Collapse/expand code blocks
- ✅ **Bracket Pair Colorization** — Colorful matching brackets
- ✅ **Find & Replace** — Full-text search with regex support
- ✅ **Multi-cursor Editing** — (via keyboard shortcuts)
- ✅ **Minimap** — Code overview sidebar
- ✅ **Snippets** — Built-in code snippets for common patterns

### File Management
- ✅ **File Explorer** — Browse and open files/folders
- ✅ **Native File Picker** — Android Storage Access Framework integration
- ✅ **Create/Rename/Delete** — Full file operations
- ✅ **Auto-save** — Automatic file saving
- ✅ **Tab Management** — Multiple files open simultaneously

### Extensions
- ✅ **Extension Marketplace** — Search and install from Open VSX Registry
- ✅ **20+ Popular Extensions** — Pre-loaded catalog (Prettier, ESLint, Python, C++, Go, etc.)
- ✅ **Install/Uninstall** — One-click extension management
- ✅ **Extension Activation** — Extensions apply settings to editor on install
- ✅ **Category Tabs** — Popular, Installed, Recommended

### Terminal
- ✅ **Built-in Terminal** — Command-line interface
- ✅ **Shell Commands** — ls, cat, pwd, echo, clear, date, node, npm, python, git
- ✅ **Tab Interface** — Terminal, Problems, Output tabs

### Source Control (Git)
- ✅ **Git Status** — View modified, added, deleted files
- ✅ **Change Indicators** — Color-coded status badges (M/A/D/U)
- ✅ **Quick Navigation** — Click to open changed files

### UI/UX
- ✅ **VS Code Dark+ Theme** — Exact VS Code color scheme
- ✅ **Command Palette** — Ctrl+Shift+P quick actions (25+ commands)
- ✅ **Keyboard Shortcuts** — Full keyboard support (Ctrl+S, Ctrl+F, Ctrl+P, etc.)
- ✅ **Responsive Design** — Works on phones and tablets
- ✅ **Activity Bar** — Sidebar navigation (Explorer, Search, Git, Debug, Extensions)
- ✅ **Status Bar** — Line/column, language, encoding, line ending
- ✅ **Breadcrumbs** — File path navigation
- ✅ **Context Menu** — Right-click actions
- ✅ **Notifications** — Toast-style messages
- ✅ **Splash Screen** — Loading screen on app start

---

## ⌨️ Keyboard Shortcuts

| Shortcut | Action |
|----------|--------|
| `Ctrl+P` | Quick Open File |
| `Ctrl+Shift+P` | Command Palette |
| `Ctrl+S` | Save File |
| `Ctrl+F` | Find |
| `Ctrl+H` | Find & Replace |
| `Ctrl+G` | Go to Line |
| `Ctrl+N` | New File |
| `Ctrl+W` | Close Tab |
| `Ctrl+B` | Toggle Sidebar |
| `Ctrl+`` ` | Toggle Terminal |
| `Ctrl+/` | Toggle Comment |
| `Ctrl+=` | Zoom In |
| `Ctrl+-` | Zoom Out |
| `Shift+Alt+F` | Format Document |
| `F2` | Rename Symbol |
| `F12` | Go to Definition |

---

## 🏗️ Architecture

```
vscode-mobile/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── assets/
│   │   │   └── editor.html          ← Full VS Code UI (Monaco Editor + JS)
│   │   ├── java/com/vscodemobile/
│   │   │   ├── App.kt               ← Application class, workspace dirs
│   │   │   ├── MainActivity.kt      ← WebView host, file operations, keyboard
│   │   │   ├── bridge/
│   │   │   │   └── WebAppBridge.kt  ← JS↔Native bridge (files, extensions, settings)
│   │   │   ├── model/
│   │   │   │   ├── FileItem.kt
│   │   │   │   └── ExtensionInfo.kt
│   │   │   ├── service/
│   │   │   │   └── CodeServerService.kt
│   │   │   ├── ui/
│   │   │   │   ├── settings/SettingsActivity.kt
│   │   │   │   └── splash/SplashActivity.kt
│   │   │   └── util/
│   │   │       └── FileUtils.kt     ← Language detection, file icons, formatting
│   │   └── res/
│   │       ├── layout/              ← Activity layouts
│   │       ├── values/              ← Colors, strings, themes (VS Code Dark+)
│   │       └── drawable/            ← Progress bar, icons
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

### How It Works

1. **MainActivity** hosts a full-screen `WebView` configured for JavaScript and local file access
2. **editor.html** is loaded from `assets/` — contains the complete VS Code UI built with:
   - **Monaco Editor** (from CDN) — the same editor engine powering VS Code
   - **Material Symbols** — icon library
   - **JetBrains Mono + Hanken Grotesk** — professional fonts
3. **WebAppBridge** (`AndroidBridge` in JS) provides native Android APIs:
   - File system read/write/create/delete/list
   - Extension install/uninstall via Open VSX Registry API
   - Settings persistence via SharedPreferences
   - File/directory pickers via Storage Access Framework
   - Toast notifications and haptic feedback
4. **Extensions** are downloaded from [Open VSX Registry](https://open-vsx.org/) (open-source VS Code extension marketplace), extracted from VSIX files, and stored locally

---

## 🔧 Troubleshooting

### Gradle Sync Failed
- Ensure JDK 17 is installed: `java -version`
- Clean project: `./gradlew clean`
- Invalidate caches: Android Studio → File → Invalidate Caches

### APK Build Errors
- Check `local.properties` has correct SDK path:
  ```
  sdk.dir=/path/to/Android/sdk
  ```

### Monaco Editor Not Loading
- Ensure internet connection on first launch (Monaco is loaded from CDN)
- After first load, Monaco is cached by WebView

### File Access Denied
- Grant storage permissions when prompted
- On Android 11+, enable "All files access" in Settings → Apps → VS Code Mobile

---

## 📦 Tech Stack

| Component | Technology |
|-----------|-----------|
| Language | Kotlin 1.9.22 |
| Editor Engine | Monaco Editor 0.45.0 |
| UI Framework | WebView + HTML/CSS/JS |
| Extension Registry | Open VSX API |
| Build System | Gradle 8.5 + AGP 8.2.0 |
| Min Android | API 26 (Android 8.0) |
| Target Android | API 34 (Android 14) |
