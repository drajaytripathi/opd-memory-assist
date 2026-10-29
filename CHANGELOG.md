# Changelog & Update Log — OPD Memory Assist

All notable changes, architectural updates, and release bumps are documented in this file.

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
