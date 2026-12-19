# OPD Memory Assist

An offline Android app that works as a doctor's associative memory in a busy outpatient clinic: link diseases, drugs, brands and clinical reminders together and see the connections in one tap.

## What it does

Every item (a disease, a drug, a brand name, a symptom, a reminder such as "do ECG") is a keyword. You link keywords to each other as you work. Searching one keyword shows its direct links, and a second box shows indirect links grouped by the keyword that connects them. A separate Reference DB tab offers a bundled list of drug-disease indications.

## Key features

- Keyword graph: two-way links between any items, with search and auto-suggest
- Direct connections and indirect clusters shown side by side
- Specialty tags (for example Cardiology, Pedia, ENT, Gastro, Pulmo, General Med); one keyword can carry several tags
- Reference DB tab: indications from PharmacotherapyDB (public domain, CC0), marked Disease-Modifying or Symptomatic, with a one-tap link into your own keywords
- Photos of drug packaging attached to keywords
- Backup to a local JSON file, restore from a file, and optional upload to your own Google Drive
- Dark clinical interface

## Download and install

Get the APK from the [latest release](https://github.com/drajaytripathi/opd-memory-assist/releases/latest) (currently version 1.005) and open it on your phone. Requires Android 7.0 (API 24) or newer. You may need to allow installs from your browser or file manager.

## Tech stack

- Kotlin with Jetpack Compose (Material 3)
- Room (SQLite) with KSP, Coil for images, Coroutines
- Google sign-in (play-services-auth) and the Drive REST API for optional backup
- Android Gradle Plugin 8.5.2, Kotlin 1.9.24, Java/JDK 17, compile/target SDK 35

## How to build

Requires JDK 17, the Android SDK and Gradle. The repository does not include a Gradle wrapper, so use a locally installed Gradle compatible with Android Gradle Plugin 8.5.2:

```
gradle assembleDebug
```

The debug APK is produced under `app/build/outputs/apk/debug/`.

## Project structure

```
app/src/main/java/.../data/       Room database, entities, DAOs, repository
app/src/main/java/.../service/    Backup and image storage
app/src/main/java/.../ui/         Compose screens, dialogs, theme, view model
app/src/main/assets/              Bundled reference indications (JSON)
```

## Privacy and data

Keywords, links, tags and photos are stored in the app's local database and private storage on your phone. Nothing is sent anywhere automatically. The network permission is used only if you choose to upload a backup to your own Google Drive. Backup files are created by you and kept where you save them.

## License

All rights reserved.
