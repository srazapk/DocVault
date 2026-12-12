# DocVault — Professional Document Reader & Editor

A personal Android document reader and PDF editor. Manual APK install only.

---

## Features

### Document Support
- **PDF** — View + full annotation editing
- **DOCX / DOC** — Word documents (text extraction)
- **XLSX / XLS** — Excel spreadsheets (table view)
- **PPTX / PPT** — PowerPoint presentations (slide text)
- **TXT / MD / CSV** — Plain text with adjustable font
- **Images** — JPG, PNG, GIF, WEBP, BMP (zoomable)

### PDF Viewer
- Smooth scroll & pinch zoom
- Night mode (inverted colors)
- Page navigation (swipe / scroll)
- Jump-to-page dialog
- Scroll handle for quick nav
- Last page memory (resumes where you left off)

### PDF Editor (Annotation Tools)
- **Highlight** — yellow/colored rectangle overlay
- **Underline** — colored underline
- **Strikethrough** — line through text
- **Freehand Draw** — pen/pencil drawing
- **Rectangle** — outline boxes
- **Text Note** — note markers
- **Color Picker** — 7 colors
- **Undo** last annotation
- **Save** annotations (stored as `.annot.json` sidecar)

### App Features
- Bottom navigation (Home / Recent / Bookmarks / Settings)
- File browser with type filters (All / PDF / Word / Excel / PPT / Images / Text)
- Search documents by name
- Sort by Name / Date / Size / Type
- Recent files (last 50) with read progress bar
- Favorites / bookmarks per PDF page
- Light / Dark / System theme
- Keep screen on while reading

---

## Build Instructions

### Requirements
- Android Studio Hedgehog (2023.1) or newer
- JDK 17
- Android SDK 34

### Steps

1. **Open project in Android Studio**
   ```
   File → Open → C:\Users\user\Desktop\UAE Setup\DocVault
   ```

2. **Wait for Gradle sync** (first sync downloads ~300 MB of dependencies)

3. **Build release APK**
   ```
   Build → Generate Signed Bundle / APK → APK → debug (for personal use)
   ```
   Or via terminal:
   ```
   cd "C:\Users\user\Desktop\UAE Setup\DocVault"
   gradlew assembleDebug
   ```
   APK location: `app\build\outputs\apk\debug\app-debug.apk`

4. **Install on phone**
   - Enable "Install unknown apps" in phone Settings → Security
   - Transfer APK to phone and tap to install

### Quick debug install (USB cable)
```
gradlew installDebug
```

---

## Permissions Required
- **Storage** — to browse and open documents on your device
- On Android 11+: grant "All files access" in Settings → Apps → DocVault → Permissions

---

## Project Structure
```
app/src/main/
├── java/com/docvault/reader/
│   ├── DocVaultApp.kt           ← Application class
│   ├── MainActivity.kt          ← Entry + navigation
│   ├── ui/
│   │   ├── home/                ← File browser
│   │   ├── recent/              ← Recent + favorites
│   │   ├── bookmarks/           ← Saved bookmarks
│   │   ├── settings/            ← App preferences
│   │   └── viewer/
│   │       ├── PdfViewerActivity.kt      ← PDF reader + editor
│   │       ├── AnnotationOverlayView.kt  ← Custom annotation canvas
│   │       ├── TextViewerActivity.kt     ← DOCX/XLSX/TXT viewer
│   │       └── ImageViewerActivity.kt    ← Image viewer
│   ├── data/
│   │   ├── db/                  ← Room database
│   │   └── repository/          ← Data access layer
│   ├── adapter/                 ← RecyclerView adapters
│   ├── model/                   ← Data models
│   └── utils/                   ← Helpers
└── res/
    ├── layout/                  ← XML layouts
    ├── drawable/                ← Vector icons
    ├── values/                  ← Colors, strings, themes
    ├── menu/                    ← Toolbar menus
    ├── navigation/              ← NavGraph
    └── xml/                     ← FileProvider, backup config
```

---

## Notes
- Annotation data saved as `yourfile.pdf.annot.json` next to the PDF
- Settings saved in DataStore (persists across installs if backup enabled)
- Min Android: 8.0 (API 26)
