<p align="center"><img src="docs/icon.png" width="160" alt="ADR PRO icon"></p>

<h1 align="center">ADR PRO</h1>

<p align="center">ELE ADR Touch PRO log merger for Android. Pull one cell from every CSV test log and merge the values into a single file.</p>

## What it does

- Pick a folder, several CSV files, or the machine TEST root (USB drive or storage) and merge a whole date folder in one tap.
- Reads one cell from each file. The default is `B9`, and you can change it in the cell settings.
- Shows the extracted values in a table. Tap a row to inspect the first rows of the source file with the target cell highlighted.
- Saves a merge history on the device so you can reopen or delete earlier batches.
- Saves the merged CSV (also auto-saved to `Documents/ADR LOG`), or shares it to other apps.
- English and Arabic interface.

## Build

Android Studio or Gradle with JDK 21:

```
gradle assembleDebug
```

Package: `com.ELE.ADR.Merger`. Kotlin, Android Views + View Binding, Room, and Samsung One UI design components.


## Repository layout

- `app/src/main`: maintained Android application source and resources.
- `app/src/test`: unit and regression tests.
- `.github/workflows`: build, test, and release automation.

Only maintained source files are kept in the repository; generated APK recovery/decompilation artifacts are not part of the build.

## Download

Get the APK from the [Releases](../../releases) page.

## License

MIT, see [LICENSE](LICENSE).

---

<p align="center">Brought to you by <b>Instinct</b></p>
