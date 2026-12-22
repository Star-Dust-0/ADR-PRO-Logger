# ADR PRO 2.3.0

Faster merges, a calmer start, and the layout fixed on narrow phones.

## Faster

- A batch of 146 samples now merges in seconds instead of the better part of a minute. Files are read as they stream, several at a time, and the folder listing is a single query.
- A drive that is already mounted and readable is used straight away, with no artificial wait.
- The "is the machine still writing this file?" check runs once, on the newest file only, instead of on every file.

## Sync first

- Opening the app with a saved TESTS folder now shows **Ready to sync** and a Sync button instead of an error. The app only reports a problem after a Sync has actually failed.
- The machine card keeps one clear Sync action. Change TESTS Folder, Disconnect Machine and Try Demo Files moved into the ⋮ menu.
- Manual import is a PRO tool now and disappears in ADR LOGER mode.
- The toolbar subtitles are shorter and are no longer cut off.
- Merge results come into view on their own when a batch finishes.

## Fixed

- Cards and the mode tabs no longer touch the screen edge on narrow phones, and every card draws its rounded corners on all four sides.
- The Excel icon in the file card and in the daily-file rows shows its own colours again instead of a solid blue square.

## Unchanged

- The machine's drive stays read-only for this app: it only ever reads.
- Everything works in Arabic and English, in light and dark.
- Merging behaviour, the target cell and the CSV output are exactly as before.

## Requirements

Android 8.0 or newer.
