# ADR PRO 2.2.0

Correctness, performance and One UI release.

## What's Fixed
- Statistics are correct for negative readings: the batch maximum is no longer reported as 0.00 when every value is negative.
- Loading a saved batch from History replaces the samples and the stats on screen instead of leaving the previous batch's rows next to it.
- Settings refuses a save location on the machine's USB drive, the same protection the main screen already had.
- The History sheet keeps working after rotation or process death: it no longer depends on a listener the activity sets once.
- A legacy export waiting for the file picker survives the activity being recreated.
- Saving to a chosen folder reports a failure when the destination cannot be opened, and no longer produces a `.csv.csv` name.
- CSV numbers are written with a dot decimal separator on every device language, so an Arabic phone cannot corrupt a CSV column.
- Sample rows with the same file name from different folders no longer collide in the list.
- The default save to `Documents/ADR LOG` works on Android 10 and newer through MediaStore instead of failing on scoped storage.

## What's Improved
- The interface never blocks on the drive: folder lookups, saves and shares run off the main thread, and share files older than an hour are cleared from the cache.
- Waits on the machine's drive are cancellable instead of sleeping the thread, and a new scan or merge cancels the previous one so stale results cannot overwrite fresh ones.
- CSV parsing compiles its patterns once, uses `java.time` for folder dates, reads a preview file once, and stops reading once the target row has been passed.
- Update checks and downloads run in a coroutine scope, always disconnect their connection, and no longer leak the progress screen state.
- Toasts and the CSV preview are one-shot events, so they are not replayed when the screen is recreated.

## One UI
- Samsung progress indicators instead of stock ones, and the tab strip and screen padding now follow `ToolbarLayout`'s adaptive margins.
- The About screen has a single update control: `AppInfoLayout`'s own button and status.
- History is a real `RecyclerView` list with One UI dividers, and the memory and sample lists use the same dividers.
- The value pill follows the theme's primary colour and dark mode instead of a fixed blue, the disconnect icon uses the danger colour token, and the target-cell dialog renders its error inline.

## Build
- Release builds are minified and resource-shrunk (R8) with keep rules for Room, One UI and the update parser.
- The One UI icon dependency is managed through the version catalog.
- The manifest no longer declares a redundant `tools:overrideLibrary` or a duplicate theming-meta tag, and the theming metadata matches the app version.

## Requirements
- Android 8.0 (API 26) or newer.
