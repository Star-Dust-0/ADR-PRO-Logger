<p align="center">
  <img src="docs/icon.png" width="112" alt="ADR PRO app icon">
</p>

<h1 align="center">ADR PRO</h1>

<p align="center">
  <strong>Turn daily ADR machine test logs into organised, shareable results.</strong>
</p>

<p align="center">
  <a href="https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest"><img src="https://img.shields.io/github/v/release/Star-Dust-0/ADR-PRO-Logger?display_name=tag&color=2563eb" alt="Latest release"></a>
  <a href="https://github.com/Star-Dust-0/ADR-PRO-Logger/blob/main/LICENSE"><img src="https://img.shields.io/github/license/Star-Dust-0/ADR-PRO-Logger" alt="MIT License"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 and newer">
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
</p>

<p align="center">
  <a href="#why-adr-pro">Why ADR PRO</a> ·
  <a href="#key-features">Features</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="#build-from-source">Build from source</a>
</p>

---

## Less manual handling. More dependable test records.

ADR PRO is an Android companion for ELE ADR testing workflows. It helps technicians collect daily CSV test results, extract the required reading, and prepare consolidated records without manually opening and copying values from file after file.

Whether your workflow uses the current **ADR LOGER PRO** output or pre-aggregated files from the **legacy ADR LOGER**, ADR PRO brings the essential tasks together in one focused interface.

## Why ADR PRO

- **Save repetitive work:** collect readings from multiple test files in a batch instead of opening each CSV individually.
- **Keep the source drive protected:** machine test files are accessed in read-only mode; exports are written to your chosen destination, not back to the machine drive.
- **Work in the field:** connect to supported USB storage through Android OTG and manage the workflow from your phone or tablet.
- **Keep records accessible:** review previous batches in the on-device history and export results when needed.
- **Use the interface you prefer:** English and Arabic are supported, including right-to-left layout, with light and dark themes.

## Key features

### Two logger workflows

| Mode | What it does |
| --- | --- |
| **ADR LOGER PRO** | Browse date-based test folders, merge the CSV files in a selected batch, and review the extracted readings. |
| **ADR LOGER (Legacy)** | Browse existing daily CSV result sheets and export or share them directly without running the merge process again. |

### Batch extraction and CSV handling

- Select a folder, multiple CSV files, or the machine's `TESTS` root.
- Process a date folder as a batch.
- Extract a configurable cell from each source file. The default target is `B9`.
- Handle common CSV variations, including quoted fields, escaped quotes, semicolon-separated data, decimal-comma values, and multiline quoted records.
- Review extracted readings in a table and inspect source-file content when needed.

### Safer file handling

- Read machine files in read-only mode.
- Wait for the USB drive to be mounted and ready before reading.
- Work from cached copies of source CSV files during parsing.
- Save merged output to the selected destination. The default export location is `Documents/ADR LOG`.
- Share exported results with compatible Android apps.

### History and updates

- Keep a local history of processed batches so earlier results can be reopened or deleted.
- Check GitHub Releases for app updates.
- Verify downloaded update files using their published SHA-256 digest before installation.

## Screens

**ADR LOGER PRO.** Pick the TESTS folder on the machine, then tap Sync when the drive is ready. Read-only, always.

<img src="docs/screenshots/pro-home.png" alt="ADR LOGER PRO home screen with the TESTS folder ready to sync" width="320">

**Manual import.** Bring in a whole folder or a few CSV files straight from the phone.

<img src="docs/screenshots/manual-import.png" alt="Manual import with the folder and CSV file options" width="320">

**ADR LOGER.** Every daily CSV file in one list, ready to preview, export or share.

<img src="docs/screenshots/legacy-files.png" alt="ADR LOGER daily CSV files with preview, share and export actions" width="320">

**Dark theme.** The same layout, made for a dim lab.

<img src="docs/screenshots/pro-home-dark.png" alt="ADR LOGER PRO in the dark theme" width="320">

**Arabic.** The whole app right to left, with the same layout and the same steps.

<img src="docs/screenshots/pro-home-ar.png" alt="ADR LOGER PRO in Arabic, right to left" width="320">

## Getting started

1. Download the latest APK from **[GitHub Releases](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)**.
2. Install ADR PRO on an Android device running Android 8.0 (API 26) or newer.
3. Connect the machine's USB storage using a compatible OTG adapter, or choose CSV files already available on the device.
4. Open the appropriate logger mode:
   - Choose **ADR LOGER PRO** to process a batch of test files.
   - Choose **ADR LOGER** to work with an existing daily result sheet.
5. Review the extracted data, then save or share the output.

> **Important:** Safely eject the USB drive through Android after finishing the workflow. ADR PRO is designed to read machine files, not to modify them.

## Requirements

- Android 8.0 (API 26) or newer.
- A compatible Android device and, when using machine storage, a supported USB OTG connection.
- CSV files generated by the supported ELE ADR logger workflows.

## Build from source

### Toolchain

- Android Studio with a compatible Android Gradle Plugin.
- JDK 21.
- Android SDK configured for the project.
- Access to the GitHub Packages dependencies used by the One UI design libraries.

### Build a debug APK

From the repository root:

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

For GitHub Packages dependencies, configure a GitHub username and a token with package read access using Gradle properties (`gpr.user`, `gpr.token`) or the environment variables `GPR_USER` and `GPR_TOKEN`. Do not commit credentials or signing keys.

## Project details

| Item | Value |
| --- | --- |
| Application ID | `com.ELE.ADR.Merger` |
| Current version | `2.1.0` |
| Minimum Android version | Android 8.0 (API 26) |
| Main technologies | Kotlin, Android, Room, and Samsung One UI design components |
| License | MIT |

## Releases and changes

- **[Download the latest release](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)**
- **[View all releases](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases)**
- **[Read the changelog](CHANGELOG.md)**

## Contributing and support

Bug reports, reproducible issues, and focused improvement proposals are welcome. Before opening an issue, check whether it has already been reported and include the Android version, app version, steps to reproduce, and relevant non-sensitive log details.

## License

ADR PRO is distributed under the [MIT License](LICENSE).

---

<p align="center"><sub>Built for practical ADR testing workflows · Brought to you by Instinct</sub></p>
