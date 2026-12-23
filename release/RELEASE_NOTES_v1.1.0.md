Refresh, uninstall and Google TV support, plus fixes found while testing them.

One new permission, `REQUEST_DELETE_PACKAGES`, which Android requires before it will open its own
uninstall dialog. Nothing is uninstalled unless you confirm. Still no `INTERNET` permission, no
tracking, no ads, no root.

## Added

- **Pull to refresh**, with a labelled bar showing each step. The list also updates by itself when you
  return to the app after something was installed, updated or removed
  ([#1](https://github.com/pgxor/com.vadhod.apkextractor/issues/1)).
- **Uninstall button** for user apps
  ([#1](https://github.com/pgxor/com.vadhod.apkextractor/issues/1)).
- **Export on devices without a folder picker**, such as Google TV. Files are saved to
  `Download/Vadhod` ([#3](https://github.com/pgxor/com.vadhod.apkextractor/issues/3)).

## Fixed

- Apps installed while Vadhod was still in memory were missing from the list
  ([#2](https://github.com/pgxor/com.vadhod.apkextractor/issues/2)).
- Pressing Back during an extraction could leave the screen unresponsive.
- Rotating the device while choosing a folder cancelled the export.
- If the export folder was deleted, every export failed. The app now asks for a new one.
- Very long app names could exceed the file-name limit.
- The keyboard covered the "No matches" message.
- The batch Extract button had no label for screen readers.

## Verification

```
25f7465d75f3f340ce7780aacd9b307304b2e4588cc3959d9739d3435b081523  vadhod-apk-extractor-v1.1.0.apk
64275d8db1ad704fc424735a2099b5031bf6d085108e899819257341b51dbd97  vadhod-apk-extractor-v1.1.0-source.zip
```

Signing certificate SHA-256, the same key as earlier releases:

```
9a7ae254b76d1d77aa91a14b144bfb49ce7ae6734bd3ff64d63296a6c04d918d
```

A rebuild from a clean clone matched this APK apart from the signature.

Tested on a moto g45 5G (Android 15), and during development on Android 10, Android 13 and Google TV 14
emulators. Not tested on a physical TV or a Samsung device.

> [!IMPORTANT]
> This will **not** install over the Google Play build, which Google signs with a different key.
> Uninstall first if you are switching sources.
