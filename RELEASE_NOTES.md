# ADR Logger 2.0.1

A One UI polish release: Settings moves into the overflow menu, and every icon now follows the theme.

## What's New

### Settings in the overflow menu
- The separate Settings button is gone from the top bar.
- **Settings** is now an item inside the three-dot menu, directly above **About**.

### Theme-aware icons
- Every icon takes its colour from the theme instead of a fixed black: the top-bar actions, the drive card's refresh / folder / disconnect icons, the Other Options cards, the history rows and the CSV rows.
- Colours come from `@color/icon_tint` / `@color/icon_tint_secondary` with a night variant, so glyphs stay legible on a dark surface.
- The destructive actions (unmount, delete) use `@color/icon_danger`, a red that brightens in dark mode.

### Fixes
- The History action in the top bar was drawn black on the dark toolbar and looked missing; it now uses the theme's icon colour.

## Requirements
- Android 8.0 (API 26) or newer.
