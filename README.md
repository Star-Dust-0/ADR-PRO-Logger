<div align="center">

<img src="docs/icon.png" alt="ADR PRO icon" width="96" height="96">

# ADR PRO

**Pull the readings out of your ADR machine's CSV logs and merge them into one clean sheet.**

![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-green)
![Version](https://img.shields.io/badge/version-2.3.1-orange)
![License](https://img.shields.io/badge/license-MIT-blue)

[Download](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest) · [Features](#features) · [Screenshots](#screenshots) · [Install](#download-and-install)

</div>

ADR PRO is an Android app for the ELE ADR Touch PRO. It reads the machine's CSV logs over USB OTG, extracts the compression readings you need, and merges a whole batch into one sheet, while leaving the machine's own files exactly as they were.

## Features

| Feature | What it does |
| --- | --- |
| **Sync from the machine** | Connect the machine over USB OTG, tap Sync, and the app reads the `TESTS` folder for you. A saved folder starts as *Ready to sync*, so opening the app never greets you with an error. |
| **TESTS folder merging** | Pick a date folder and every CSV inside it is read, the chosen cell is extracted, and the batch is merged into one file. A 146-file batch takes seconds. |
| **Daily CSV export** | In ADR LOGER mode the daily result sheets are listed as they are, ready to preview, share or export, with no merging step. |
| **Read-only, by design** | The app asks Android for read access only, never writes to the machine's drive, and refuses to save merged files back onto it. Your machine's own logs stay untouched. |
| **Arabic and English** | Full translations in both languages, including a right-to-left layout that mirrors the whole interface. |
| **Light and dark** | Both themes follow the phone, with Samsung One UI cards, tabs and buttons in each. |

## Screenshots

<div align="center">

| Ready to sync | Manual import | Daily files |
| --- | --- | --- |
| <img src="docs/screenshots/pro-home.png" width="220"> | <img src="docs/screenshots/manual-import.png" width="220"> | <img src="docs/screenshots/legacy-files.png" width="220"> |
| **Dark theme** | **Arabic, right to left** | |
| <img src="docs/screenshots/pro-home-dark.png" width="220"> | <img src="docs/screenshots/pro-home-ar.png" width="220"> | |

</div>

## Download and install

The current version is **2.3.1**. Get the signed APK from the [latest release](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest):

1. Download the APK.
2. Open it on the phone.
3. Allow installing from that source when Android asks.
4. Connect the machine over USB OTG and pick the `TESTS` folder once.

## Requirements

- Android 8.0 or newer.
- A USB OTG cable to read the machine's drive.
- An ELE ADR Touch PRO machine that writes CSV logs.

## Project structure

```
ADR-PRO-Logger/
├── app/
│   ├── build.gradle.kts          app module, SDK levels and signing
│   ├── proguard-rules.pro        release shrinking rules
│   └── src/
│       ├── main/                 app code and resources
│       ├── test/                 unit tests
│       └── androidTest/          instrumented tests
├── docs/
│   ├── icon.png                  app icon used by this README
│   └── screenshots/              the screenshots above
├── gradle/                       version catalog and wrapper
├── .github/workflows/            build and emulator QA pipelines
├── build.gradle.kts              root build file
└── settings.gradle.kts           module list
```

## Branches and releases

`main` is the only branch, and every change lands on it. Releases are cut from `main` as signed APKs published on the [releases page](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases), and the notes for each one live in `RELEASE_NOTES.md`, not in this file.

## License

MIT. See [LICENSE](LICENSE).

<div align="center">

**brought to you by [Instinct](https://instinct.com)**

</div>
