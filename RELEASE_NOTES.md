# ADR Logger 2.0.2

The merge history is now a real One UI bottom sheet, built from the same design library as the rest of the app.

## What's New

### One UI bottom sheet for Previous Batch Merges
- The hand-rolled sheet is gone. The history now opens in `SemBottomSheetDialogFragment` from `tribalfs/oneui-design`, so it skips the half-expanded state, uses One UI's sheet width, rounded corners and drag handle, and carries the library's sheet title style and divider.
- Every history entry is a One UI `CardItemView`: folder icon, batch name, and the date, sample count and target cell underneath, with the divider between rows handled by the library.
- The delete action sits at the end of the row and keeps the destructive red.
- Tapping a row still reopens that batch in ADR LOGER PRO.

### Kept from 2.0.1
- Settings lives inside the three-dot menu, directly above About.
- Every icon takes its colour from the theme, so nothing turns black on a dark background.

## Requirements
- Android 8.0 (API 26) or newer.
