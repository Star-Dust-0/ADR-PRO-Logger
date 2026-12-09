# ADR PRO 1.1.0

This release is the One UI redesign, with a settings page, a chosen save location, an
in-app update checker, and protection for the machine's files.

## One UI redesign

- A new look in the Samsung One UI style: a large title that collapses into the top bar,
  rounded cards with grouped rows, and round accent icons.
- Light and dark themes, with the same layout in Arabic and in right-to-left.
- The home page is organised into four parts: batch source, batch, export, and the
  extracted values table.

## Settings

- A settings page, opened from the gear in the top bar.
- Change the target cell, add file names next to the values, and see the app version.

## Save location

- Choose the folder where merged CSV files are saved. The choice is kept after a restart.
- The default stays Documents/ADR LOG.
- The machine's own drive cannot be chosen: the app never writes to it.

## Updates

- The app checks GitHub for a new version once a day when it opens, and you can check by
  hand. Only the version number is compared; nothing about you or the phone is sent.
- The update downloads inside the app, is checked against its SHA-256, then opens the
  normal Android install screen.

## Protection for the machine's files

- The app now has read-only access to the machine's folder, and gives up any write access
  an older version held.
- Nothing is scanned when the app opens. Reading starts only when you tap Sync, and only
  after Android reports the drive as mounted and stable.
- While the drive is not ready, a waiting card appears with a Retry button, and nothing is
  read from it.
- Every CSV is copied into the app cache and read from the copy, so the machine's file is
  never held open while it is parsed.
- A file the machine is still writing is refused instead of being merged half written.
- "Finish and disconnect" replaces Unmount. It releases the app's access and tells you to
  eject the drive from the phone before unplugging the cable.

## Notes

- Merging behaviour, the target cell and the CSV output are unchanged.
- Requires Android 7.0 or newer.
