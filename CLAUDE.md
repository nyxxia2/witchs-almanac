# Witch's Almanac — Android app

One Android app with two parts:
1. **The Almanac.** The web app (`app/src/main/assets/www/index.html`, with its fonts) runs full screen in a WebView and works offline. Spells, location and theme are saved inside the app.
2. **The "Moon tonight" home-screen widget.** It draws tonight's moon on the wheel of the lunar month (Grimoire Noir style) and opens the app when tapped.

Plain Java and the Android framework only, with no libraries. AGP 8.5.2, Gradle 8.7, compileSdk/targetSdk 34, minSdk 26.

## How the APK gets built

`.github/workflows/build.yml` builds the app on GitHub whenever `main` changes, and publishes `WitchsAlmanac.apk` on the repository's Releases page. The newest APK is always at:
`https://github.com/<user>/<repo>/releases/latest/download/WitchsAlmanac.apk`

- Every build is signed with the same key, so a new APK installs over the old one and keeps the saved spells. **Never replace or regenerate the keystore**: a different key forces uninstalling the app, which deletes the saved spells.
- The repository is public, so the key and its passwords are never committed. On GitHub they come from the repository secrets `ALMANAC_KEYSTORE_BASE64`, `ALMANAC_STORE_PASSWORD` and `ALMANAC_KEY_PASSWORD`. Locally they are `app/almanac.keystore` and `keystore.properties` (`storePassword`, `keyPassword`), both ignored by git. GitHub secrets cannot be read back, so the local keystore file is the only readable copy: keep a backup of it.
- `versionCode` is the GitHub run number, so each build counts as newer.
- To build locally: `./gradlew assembleRelease` (Android SDK, the keystore and `keystore.properties` required). The APK is at `app/build/outputs/apk/release/app-release.apk`.

## Files

- `MainActivity.java`: the WebView. It pads the view clear of the system bars. Back closes an open sheet, then steps back through the tabs. `AlmanacBridge` gives the page `setSouth(boolean)` (so the widget follows the app's hemisphere) and `canPinWidget()` / `pinWidget()` (the "Add the moon widget" button in the location sheet).
- `Astro.java`: line-by-line Java port of the web app's moon maths. It was checked to match the web app exactly for every day from 2025 to 2027 in three time zones. **Do not change the maths**; if `index.html`'s maths changes, port the change here.
- `MoonRenderer.java`: draws the widget bitmap: the wheel, the moon (same path geometry as `moonInner()`), the text, and a wide or square layout.
- `MoonWidgetProvider.java`: redraws every 30 minutes, just after midnight, on resize, and on time, time-zone or boot events.
- `WidgetSettingsActivity.java`: the widget's settings (long-press the widget): a preview and the see-through background switch.

## Rules for index.html

The same as the web app: don't touch the astronomy, the lore data or the scoring. UI changes go below the "Presentation" comment. Keep `www/index.html` in step with the web version, except for the two `AlmanacBridge` additions.
