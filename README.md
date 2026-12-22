<div align="center">

<img src="docs/icon.png" alt="ADR PRO app icon" width="96" height="96">

# ADR PRO

**ELE ADR Touch PRO Log Merger.** Pull the compression readings out of your ADR machine's CSV logs, merge them into one clean sheet, and leave the machine's own files exactly as they were.

[![Latest release](https://img.shields.io/github/v/release/Star-Dust-0/ADR-PRO-Logger?label=release&color=0c5e95)](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-0c5e95)](https://github.com/Star-Dust-0/ADR-PRO-Logger/blob/main/LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-0c5e95?logo=android&logoColor=white)](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)

[Download](#download) &nbsp;·&nbsp; [Screens](#screens) &nbsp;·&nbsp; [Features](#features) &nbsp;·&nbsp; [How it works](#how-it-works) &nbsp;·&nbsp; [FAQ](#faq)

</div>

---

## Screens

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/pro-home.png" alt="ADR LOGER PRO ready to sync" width="240"><br><sub><b>Ready to sync</b><br>One tap loads the TESTS folder</sub></td>
    <td align="center"><img src="docs/screenshots/manual-import.png" alt="Manual import" width="240"><br><sub><b>Manual import</b><br>A folder, or a few files</sub></td>
    <td align="center"><img src="docs/screenshots/legacy-files.png" alt="Daily CSV files" width="240"><br><sub><b>Daily files</b><br>Preview, share, export</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/pro-home-dark.png" alt="Dark theme" width="240"><br><sub><b>Dark theme</b><br>Made for a dim lab</sub></td>
    <td align="center"><img src="docs/screenshots/pro-home-ar.png" alt="Arabic, right to left" width="240"><br><sub><b>Arabic</b><br>The whole app, right to left</sub></td>
    <td align="center"><sub>Screens shown at a 360dp phone width.</sub></td>
  </tr>
</table>

## Features

| | |
| --- | --- |
| **Sync from the machine** | Connect the machine over USB OTG, tap Sync, and the app reads the `TESTS` folder for you. A saved folder starts as *Ready to sync*, so opening the app never greets you with an error. |
| **TESTS folder merging** | Pick a date folder and every CSV inside it is read, the chosen cell is extracted, and the batch is merged into one file. A 146-file batch takes seconds. |
| **Daily CSV export** | In ADR LOGER mode the daily result sheets are listed as they are, ready to preview, share, or export, with no merging step. |
| **Read-only, by design** | The app asks Android for read access only, never writes to the machine's drive, and refuses to save merged files back onto it. Your machine's own logs stay untouched. |
| **Arabic and English** | Full translations in both languages, including a right-to-left layout that mirrors the whole interface. |
| **Light and dark** | Both themes follow the phone, with Samsung One UI cards, tabs and buttons in each. |

## How it works

1. **Connect** the machine to your phone with a USB OTG cable and wait for Android to show the drive.
2. **Tap Sync** on the machine card. The app checks the drive is mounted and readable before it reads a single file.
3. **Pick a date folder** (PRO) or a daily file (LOGER). PRO extracts the target cell from every file in the batch and merges them.
4. **Save or share.** Results are saved to the folder you chose, the default being `Documents/ADR LOG`, and the batch is kept in History so you can reopen it later.

## Download

**[Get the latest release](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)** from the releases page, install the `.apk`, and the app checks for updates by itself from then on.

**Requirements**

- Android 8.0 (API 26) or newer.
- A supported USB OTG connection when you read from the machine.
- CSV files produced by the supported ELE ADR logger workflows.

## FAQ

<details>
<summary><b>Can the app damage the files on my machine?</b></summary>

No. The app holds read-only access to the machine's drive, never creates, renames, moves or deletes anything there, and will not accept that drive as a save location. It also checks that a file has stopped growing before it reads it, so a log the machine is still writing is skipped rather than half-read.
</details>

<details>
<summary><b>Which cell does it read?</b></summary>

`B9` by default. You can change the target cell in Settings, and the whole batch is re-read with the new cell.
</details>

<details>
<summary><b>Where are merged files saved?</b></summary>

`Documents/ADR LOG` unless you pick another folder in Settings. The choice is remembered, and the machine's drive cannot be chosen.
</details>

<details>
<summary><b>Does it need an internet connection?</b></summary>

Only for update checks. Merging, exporting and history all work offline.
</details>

<details>
<summary><b>Does it work in Arabic?</b></summary>

Yes. Switch the phone to Arabic and the app follows, with a mirrored layout and Arabic labels throughout.
</details>

## Technical details

| Item | Value |
| --- | --- |
| Application ID | `com.ELE.ADR.Merger` |
| Version | 2.3.1 |
| Minimum Android | 8.0 (API 26) |
| Built with | Kotlin, AndroidX, Room, and Samsung One UI design components |
| License | MIT |

## Acknowledgements

- The One UI components come from the open source [One UI Design library](https://github.com/tribalfs/oneui-design).
- Built on AndroidX, Jetpack and Kotlin.

## License

ADR PRO is released under the [MIT License](LICENSE). Copyright (c) 2026 Mohamed Elnaggar.

---

<div align="center">
<sub>Built by <b>Mohamed Elnaggar</b> · Brought to you by <a href="https://instinct.com">Instinct</a></sub>
</div>
