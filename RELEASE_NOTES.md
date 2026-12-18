# ADR Logger 2.0.0

A complete redesign powered by Samsung's **OneUI 8** design library (`tribalfs/oneui-design`), adding full support for the legacy **ADR LOGER** alongside **ADR LOGER PRO**, plus a native OneUI **About** screen with in-app update checks.

## What's New

### Native OneUI 8 Redesign
- Rebuilt from the ground up with `tribalfs/oneui-design` (`ToolbarLayout`, `RoundedTabLayout`, `RoundedLinearLayout`, `CardItemView`, `SwitchItemView`, `Separator`, `SemToast`, and OneUI dialogs).
- Simpler, faster layout: machine `TESTS` folders and files appear directly on the main screen with one-tap actions.
- Full light/dark mode and Arabic / English RTL support.

### Dual Mode: ADR LOGER PRO & ADR LOGER
- Top pill selector (`ADR LOGER PRO` / `ADR LOGER`) remembers your active logger mode.
- **ADR LOGER PRO**: Lists date subfolders in `TESTS` with a **Merge** button, live stats, extracted values table, and Share / Save CSV actions.
- **ADR LOGER (Legacy)**: Lists pre-aggregated daily CSV sheets (such as `17_12_26.CSV`) directly from `TESTS` memory sorted newest-first, with **Export** and **Share** buttons and tap-to-preview — no merging step needed.
- Keeps full read-only OTG protection, mount readiness check, and cache-copy reading.

### OneUI About & Updates Screen
- New **About** page (`AppInfoLayout`) accessible from the toolbar menu and Settings.
- Automatically checks GitHub Releases for updates, downloads verified APKs, and launches the Android installer.

## Requirements
- Android 8.0 (API 26) or newer.
