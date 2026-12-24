Packaging-only release. **The app works exactly the same as 1.1.0**, so there is no need to hurry if you
already have it.

## Fixed

- The APK of 1.1.0 contained one text file, the Nunito font licence, with Windows line endings. F-Droid
  rebuilds the app on Linux and compares the result, so that one file made its check fail. The project now
  uses the same line endings on every machine.

For the new features (refresh, uninstall, Google TV export), see
[v1.1.0](https://github.com/pgxor/com.vadhod.apkextractor/releases/tag/v1.1.0).

## Verification

```
8074121ff2b146dedf9cce2f4a20c1a190379bc6fbfafe51eb5e896dd7536654  vadhod-apk-extractor-v1.1.1.apk
5b2d39a73a495fb5f07ab48be9fec2938997a9c1f386a5baacdb8f97895b6799  vadhod-apk-extractor-v1.1.1-source.zip
```

Signing certificate SHA-256, the same key as earlier releases:

```
9a7ae254b76d1d77aa91a14b144bfb49ce7ae6734bd3ff64d63296a6c04d918d
```

> [!IMPORTANT]
> This will **not** install over the Google Play build, which Google signs with a different key.
> Uninstall first if you are switching sources.
