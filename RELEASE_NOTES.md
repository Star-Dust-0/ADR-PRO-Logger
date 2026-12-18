# ADR Logger 2.0.3

Three changes on top of 2.0.2. Nothing else in the app moves.

## What's New

### Icons from the official One UI icon library
- Every icon now comes from `io.github.oneuiproject:icons:1.1.0` (`ic_oui_*`). The fifteen hand-drawn vectors are deleted.
- Each glyph sits in the same slot as before, at the same size and with the same tint the screen already used, so the layout does not move.
- Where the library has no matching glyph, the closest real one stands in and is named here rather than drawn: a CSV file uses the library's Excel file-type mark, and the CSV row in Other Options uses the document outline.

### History sheet as plain One UI rows
- The history sheet keeps its existing container and title. Inside it, the entries are now plain list rows - icon, title, summary, and the delete action at the end of the row - separated by a thin divider, instead of cards inside a card.
- Tapping a row still reopens that batch in ADR LOGER PRO.

### Buttons
- Every button is the filled pill from the About page (`OneUI.ContainedButton`): the Retry button was the last outline one, and Export and Merge now use the same style.

## Requirements
- Android 8.0 (API 26) or newer.
