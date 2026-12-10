# Hussein - Android app (native, v3.0.0)

Fully native Kotlin app for https://hussein.loc.cc — no browser view inside
the app at all.
Plain Android Views, HttpURLConnection, org.json, background-thread image
loading with memory + disk cache. Dark theme, fa/ar/en, RTL support.

Screens: Home (hero, socials, clock, ticker, skills, resume, works, blog),
Gallery (grid + full-screen viewer), Apps (download / open), AI Chat,
Contact form. Deep links for hussein.loc.cc and /post/<lang>/<slug> open
natively. Self-update check against GitHub releases.

Content comes from the site API:
- `GET /api/public` — content, gallery ids, flags
- `GET /api/apps` — projects/apps list
- `POST /api/chat` — AI chat (only when enabled on the site)
- `POST /api/contact` — contact form (only when enabled on the site)

Cached content shows instantly on launch, even offline, then refreshes.

## Build on GitHub
Same signing as v2.0.0 (same keystore, alias `hussein`). Secrets
`KEYSTORE_BASE64` + `KEYSTORE_PASSWORD` are already set in the repo.
Actions -> Build APK -> Run workflow, or push a tag like `v3.0.0` ->
APK is attached to a GitHub Release automatically.

## Push into the existing repo (Termux, from the phone)
This project replaces the browser-based v2.0.0 code in `Xruntime-lab/Hussein-Android`.
First tag v2.0.0 as a fallback, then swap the files.

```sh
cd /storage/emulated/0
git clone https://github.com/Xruntime-lab/Hussein-Android.git Hussein-Android-repo
cd Hussein-Android-repo
git tag browser-v2.0.0
git push origin browser-v2.0.0
rm -rf app .github build.gradle.kts settings.gradle.kts gradle.properties .gitignore README.md
cp -r /storage/emulated/0/Hussein-Android-native/. /storage/emulated/0/Hussein-Android-repo/
git add -A
git commit -m "Hussein app v3.0.0 native (no browser view)"
git branch -M main
git push -u origin main
git tag v3.0.0
git push origin v3.0.0
```

Then check Actions: the tag build publishes `Hussein.apk` as Release v3.0.0.
Install it over v2.0.0 — same package id and same signing key, so it
updates in place. If Android complains about the signature, uninstall
v2.0.0 first and install fresh.

## Notes
- No secrets or keystore files are in this project.
- The admin panel stays browser-only (hussein.loc.cc/admin).
- `/api/public` is a new server endpoint; until it is deployed on the
  site, the app shows the last cached content (or the offline screen
  on first launch).
