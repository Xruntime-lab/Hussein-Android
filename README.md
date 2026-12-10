# Hussein - Android app

Native Android app (Kotlin) that shows https://hussein.loc.cc with pull-to-refresh,
progress bar, offline screen, correct back button, external links and file downloads.

## Build on GitHub
1. Repo -> Settings -> Secrets and variables -> Actions -> New repository secret:
   - `KEYSTORE_BASE64`  = content of keystore-base64.txt
   - `KEYSTORE_PASSWORD` = the keystore password
2. Actions -> Build APK -> Run workflow  (APK appears as artifact)
   or push a tag like `v2.0.0` -> APK is attached to a GitHub Release automatically.
