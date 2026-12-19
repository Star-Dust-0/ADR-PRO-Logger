# Changelog

## [2.2.0] - 2026-12-19

### Fixed
- Correct statistics for all-negative batches (no more 0.00 maximum).
- Loading a history batch replaces the visible samples and stats.
- Settings rejects a save location on the machine's USB volume.
- The history sheet works after rotation or process death.
- A pending legacy export survives activity recreation.
- Saving reports a failure when the destination cannot be opened, and no longer writes `.csv.csv`.
- CSV numbers always use a dot decimal separator, whatever the device language.
- Sample ids are unique across folders with the same file names.
- The default `Documents/ADR LOG` save works on Android 10+ via MediaStore.

### Improved
- All drive and file I/O moved off the main thread; share files older than an hour are cleaned up.
- Cancellable waits instead of `Thread.sleep`, and superseded scans/merges are cancelled.
- CSV parsing: hoisted patterns, `java.time` date parsing, single-pass preview, early stop at the target row.
- Update check and download use a coroutine scope, always disconnect, and drop the unused progress screen.
- Toasts and the CSV preview are one-shot events.

### One UI
- `SeslProgressBar`, `ToolbarLayout`-driven padding, a single update control on About.
- History is a `RecyclerView` with One UI dividers; the other lists use the same dividers.
- Theme-aware value pill, danger colour token, `TextInputLayout` for the cell dialog.

### Build
- R8 minification and resource shrinking with keep rules.
- Version catalog for the One UI icons.
- Manifest and theming metadata cleanup.

## [2.1.0] - 2026-12-18

### Fixed
- Correct CSV parsing for quoted commas/semicolons, escaped quotes, decimal-comma semicolon CSV, and multiline records.
- Correct detailed CSV escaping for filenames and extracted values.
- Reject invalid Excel cell references outside worksheet bounds.
- Prevent silent success when the selected output document cannot be opened.
- Require valid SHA-256 and file-size metadata for downloaded updates; validate redirect destinations.
- Avoid destructive Room migration fallback to protect saved batch history.

### Improved
- Store new batch-history extracted values as valid JSON arrays without changing the existing database schema.
- Add regression tests for CSV parsing, export escaping, multiline records, and worksheet limits.
