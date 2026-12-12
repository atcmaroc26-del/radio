# Egyptian Radio (راديو مصر)

A native Android radio player for Egyptian stations, built with Kotlin and Jetpack
Compose. Link-out streaming — the app never hosts, records or re-broadcasts audio.

## Features

- Curated Egyptian stations plus **user-added stations by URL** and a public
  **Radio Browser** directory
- Real media-session **queue**: next/previous work from the notification,
  lockscreen, Bluetooth and Android Auto
- **Automatic reconnect** with exponential backoff, plus an explicit
  "stream unavailable → Retry" state
- Favourites (sortable: A→Z, recently added, most played), playlists with
  reorder, recently played and "continue listening"
- Sleep timer, equalizer with device-safe clamping, bilingual English / العربية,
  light / dark / system themes
- Foreground playback with proper `POST_NOTIFICATIONS` handling

## Build

```bash
./gradlew assembleDebug      # debug APK (Google test ad IDs)
./gradlew testDebugUnitTest  # unit tests
./gradlew bundleRelease      # Play AAB (needs keystore.properties)
```

Requires JDK 17 and Android SDK 36 (`compileSdk = 36`, `minSdk = 26`).

## Configuration (never committed)

Copy the template and fill in your own values. Both files are git-ignored:

```properties
# local.properties
admob.app.id=ca-app-pub-XXXXXXXX~YYYYYYYY
admob.banner.unit.id=ca-app-pub-XXXXXXXX/ZZZZZZZZ

# keystore.properties
storeFile=/absolute/path/to/release-keystore.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Without them the build still succeeds: debug builds use Google's official test ad
IDs and release builds are unsigned (so they cannot be uploaded by accident).

## Continuous integration

`.github/workflows/android.yml` builds on every push to `main` / `arena/**`:

| Job | Trigger | Output |
| --- | --- | --- |
| `build` | every push / PR | unit tests, lint, **debug APK** (`egyptian-radio-debug-apk`) |
| `release` | push of a `v*` tag | **signed-or-unsigned AAB + release APK**, attached to the GitHub release |

### Signing for Play (one-time, 5 minutes)

Play rejects unsigned bundles, so add your upload key as repository secrets:

```bash
# create an upload key (keep the .jks file safe — losing it means a new key)
keytool -genkeypair -v -keystore upload-keystore.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000

# base64 it and store all four as GitHub secrets
base64 -w0 upload-keystore.jks | pbcopy   # or: base64 -w0 upload-keystore.jks
gh secret set KEYSTORE_BASE64   < <(base64 -w0 upload-keystore.jks)
gh secret set KEYSTORE_PASSWORD --body "<store password>"
gh secret set KEY_ALIAS         --body "upload"
gh secret set KEY_PASSWORD      --body "<key password>"
```

Then `git tag v1.3.1 && git push origin v1.3.1` produces a signed AAB you can
upload straight to the Play Console.

## Publishing checklist (Google Play)

- [ ] Replace `PRIVACY_POLICY_URL`, `SUPPORT_EMAIL` and `SUPPORT_URL` in
      `app/build.gradle.kts` with your real destinations
- [ ] Host `docs/PRIVACY.md` publicly (Play requires a reachable URL)
- [ ] Add your production AdMob app ID + banner unit ID via `local.properties`
- [ ] Create the release keystore and sign the bundle
- [ ] Complete the Data safety form using `docs/PRIVACY.md` as the source of truth
- [ ] Content rating questionnaire → this is a music/radio app, Teen, ads present
- [ ] App access → all functionality is available without login
- [ ] Target API 36 requirement satisfied

## Testing

Unit tests cover the data layer (no destructive migrations, URL validation,
playlist ordering) and guard against regression of the shipped-with-expired-token
bug. CI (`.github/workflows/android.yml`) runs tests, lint and a debug build on
every push and PR.

## Legal

- `docs/PRIVACY.md` — privacy policy
- `NOTICE.md` — attributions, directory etiquette, takedown process
- Only publicly advertised stream endpoints are used; no DRM circumvention, no
  session tokens, no bundled broadcaster artwork
