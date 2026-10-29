# Changelog & Update Log — OPD Memory Assist

All notable changes, architectural updates, and release bumps are documented in this file.

---

## [1.002] — 2026-10-29 (System Window Insets, Responsive Top Bar & New App Icon)

### Added
- **New Clinical Neural Network App Icon**:
  - Replaced temporary icon with a custom-designed high-resolution emblem featuring a glowing neural synapse cluster fused into a modern medical Rx cross on deep dark slate background.
  - Bicubic downscaled and deployed across all density mipmaps (`mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi`).

### Fixed
- **Status Bar Collision & Overlap**:
  - Edge-to-edge drawing on modern Android devices (Android 14/15) caused top navigation elements to sit behind the system status bar (overlapping clock, network, and battery indicators).
  - Added `Modifier.statusBarsPadding()` with unified `DarkCard` background to the top bar container to guarantee clean separation below the system status bar.
- **Top Action Bar Responsive Overflow**:
  - Tightened touch bounds using `defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)` and compact padding on action buttons (`All`, `Photo`, `Sync`, `Link`).
  - Added `maxLines = 1` to prevent vertical wrapping/squishing of the `+ Link` button on narrow physical phone displays.
- **Bottom Navigation Bar Insets**:
  - Added `Modifier.navigationBarsPadding()` to `BottomStatusBar` so the system gesture pill/home buttons never obscure offline status and footer guidance text.

---

## [1.001] — 2026-10-29 (Global Specialization Tags & App Icon Upgrade)

### Added
- **Global Specialization Tags System**:
  - `GlobalTagEntity`: Represents clinical specializations (`Cardiology`, `Pedia`, `ENT`, `Gastro`, `Pulmo`, `General Med`).
  - `KeywordTagCrossRef`: Relational many-to-many join table allowing multi-specialization drug indexing.
  - Room Database upgraded to schema version `2` with pre-populated medical tags.
- **Top Tabbed Navigation Structure**:
  - Horizontally scrollable pill tabs directly underneath the top app bar (`[All]`, `[Cardiology]`, `[Pedia]`, `[ENT]`, `[Gastro]`, `[Pulmo]`, `[+ Tag]`).
  - Active tab highlighting and quick switching between departments.
  - `+ Tag` modal dialog to create custom clinical tags on the fly.
- **Scoped Specialization Search**:
  - When a tag is active, the search box switches to scoped mode (*"Search inside Cardiology..."*).
  - Autocomplete query suggestions are scoped strictly to keywords tagged under that specialization.
  - Red "All" directory list dynamically filters to the active tag.
- **Shortlisted App Icon Applied**:
  - High-resolution 512x512 medical logo generated into mipmap launcher icons (`ic_launcher.png`, `ic_launcher_round.png`) across all densities (`mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi`).
- **Enhanced JSON Backup & Restore**:
  - Database JSON export/import upgraded to version 2, serializing `tags` and `keyword_tag_links` alongside graph nodes and edges.

---

## [1.000] — 2026-10-29 (Initial Stable Release)

### Added
- **Bidirectional Associative Graph Engine**:
  - `KeywordEntity`: Represents any clinical entity (Disease, Drug, Brand Name, Sign, Symptom, or Clinical Action).
  - `KeywordLinkEntity`: Symmetrical bidirectional link table allowing many-to-many relationships without rigid schema bloat.
  - Room SQLite DAOs for sub-millisecond autocomplete, 1-hop direct retrieval, and 2-hop cluster queries.
- **Instant Google-Style Autocomplete**:
  - Live query dropdown as you type with real-time link count badge.
  - "+ Add to Memory" quick action for new terms.
- **Dual OPD Connection View**:
  - **Box 1 (Direct Connections)**: Emerald green accent displaying all 1-hop connected items. Tap any chip to immediately refocus the search.
  - **Box 2 (Indirect Clusters)**: Indigo accent grouping all 2-hop connections by their direct connector (e.g. *Via Pantop DSR $\rightarrow$ GERD, Gastritis*).
- **Red "All Keywords" Directory Button**:
  - Distinct `#EF4444` Red button in top app bar.
  - Fullscreen A-Z alphabetical directory with instant search filter, link count chips, and delete options.
- **Drug Packaging / Strip Photo Capture**:
  - Camera snap & Gallery picker integration via modern Android ActivityResultContracts.
  - Automatic downscaling & lossy WebP compression (~800x800px, ~100–120 KB per photo).
  - Photo badges on drug chips and fullscreen high-resolution viewer modal via Coil.
- **Cloud & Local Backup (100% Free)**:
  - Direct Google Drive REST API integration using personal Google Account (`drive.file` scope).
  - Offline local JSON file export & import for device transfer and WhatsApp sharing.
- **Initial OPD Dataset**:
  - Pre-populated with common OPD clinical clusters (Heart Burn, Pantop DSR, Sucral O, do ECG, Bronchial Asthma, Levosalbutamol, Budecort, Type 2 DM, Metformin, Glimepiride, PCOS, Spironolactone, Hypertension, Telmisartan, Amlodipine).

### Performance & Size
- R8 minification and resource shrinking enabled.
- Standalone optimized release APK: **1.82 MB** (`OPD-Memory-Assist-v1.0-release.apk`).
