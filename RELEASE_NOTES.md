# ADR PRO 2.3.1

A hotfix for merging a date folder, plus polish on the card and in Arabic.

## Fixed

- **Merge on a date folder works.** Tapping Merge on a date subfolder inside TESTS used to report that no CSV files were found, because the app read the parent TESTS folder instead of the folder you tapped. It now reads the folder you tapped.
- **A drive that drops out mid-scan is reported.** In ADR LOGER mode, if the machine's drive disconnects while the folder is being read, the card now shows that it is waiting for the machine instead of an empty file list.
- **English names line up in Arabic.** Folder and file names such as `TESTS` or `20_12_26` now start on the same side as their Arabic subtitle instead of being pushed to the opposite edge.
- **The ⋮ menu keeps up.** Disconnect Machine enables and disables as soon as the mode or the saved folder changes, without waiting for a tab switch.

## Changed

- **Sync is the primary action.** The Sync button on the machine card now uses the app's primary colour, and the refresh icon in the card header is hidden while that card is showing, so there is one clear way to rescan.
- **Manual import is fully hidden in ADR LOGER mode.** The empty card container that used to stay behind under the section is gone with the rest of the section.

## Unchanged

- The machine's drive stays read-only for this app: it only ever reads.
- Everything works in Arabic and English, in light and dark.
- Merging behaviour, the target cell and the CSV output are exactly as before.

## Requirements

Android 8.0 or newer.
