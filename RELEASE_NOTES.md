# ADR Logger 2.0.1

One UI correction on top of the 2.0 redesign: Settings now lives inside the overflow menu.

## What's New

### Settings in the overflow menu
- The separate Settings button is gone from the top bar.
- **Settings** is now an item inside the three-dot menu, directly above **About**, the way One UI does it.
- Nothing else about the layout changed.

## The 2.0 redesign
- Rebuilt with Samsung's **OneUI 8** design library (`tribalfs/oneui-design`): `ToolbarLayout`, `RoundedTabLayout`, `CardItemView`, `SwitchItemView`, `SemToast` and One UI dialogs.
- Two loggers in one app: the **ADR LOGER PRO** / **ADR LOGER** pill at the top switches between merging a TESTS date folder and listing pre-aggregated daily CSV sheets.
- **ADR LOGER PRO**: date subfolders with a Merge button, live stats, the extracted values table, and Share / Save CSV.
- **ADR LOGER (Legacy)**: daily CSV sheets such as `17_12_26.CSV`, newest first, with Export and Share and tap-to-preview.
- Read-only OTG protection, mount readiness check and cache-copy reading kept.
- **About** page with an in-app update check against GitHub Releases.
- Light and dark themes, Arabic and English with RTL.

## Requirements
- Android 8.0 (API 26) or newer.
