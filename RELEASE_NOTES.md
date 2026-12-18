# ADR PRO 2.1.0

Reliability and data-integrity release.

## What's Fixed
- Parse CSV records with quoted delimiters, escaped double quotes, semicolon separators (including decimal-comma values), and quoted fields spanning multiple physical lines.
- Escape filenames and extracted values correctly in detailed CSV exports.
- Validate target-cell references against Excel worksheet limits before saving settings.
- Preserve existing Room history by removing destructive migration fallback.
- Store newly extracted history values as valid JSON arrays while retaining compatibility with the existing database column.
- Report a failed document write when the selected destination cannot be opened.
- Require a valid GitHub SHA-256 digest and positive asset size before offering an update.
- Validate cached update metadata and the final HTTPS download host after redirects.

## Regression Tests
- Quoted delimiters and escaped quotes.
- Semicolon-delimited CSV.
- Detailed CSV escaping.
- Multiline quoted-record extraction.
- Excel worksheet boundary validation.

## Requirements
- Android 8.0 (API 26) or newer.
