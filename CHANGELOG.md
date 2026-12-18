# Changelog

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
