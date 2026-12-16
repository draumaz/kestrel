---
name: kestrel-release
description: Build the signed R8 release APK for Kestrel for Reddit, publish a GitHub Release with notes comparing changes since the previous version, and install and verify the release on the developer's Pixel phone. Use when cutting/publishing a new version, building release APKs, or installing R8 builds on the Pixel.
---

# Kestrel Release

Build the R8-minified phone release, publish a GitHub Release with notes comparing changes since the previous release, and install the release on the developer's Pixel phone.

### Preconditions

- Clean `main` synced with `origin` (`git status --short --branch`), on JDK 17. Kestrel has a single `:app` module — there is no Wear OS companion to bump or build.
- `app/build.gradle.kts` has the next `versionCode` (+1) and matching `versionName`.
- Per `CLAUDE.md`, also add a release entry at the top of `CHANGELOG` in `app/src/main/java/xyz/draumaz/kestrel/feature/about/WhatsNew.kt`; `WhatsNewTest` checks the newest entry matches this build's version.
- Release signing: `app/build.gradle.kts` reads the gitignored `keystore.properties` (or the older `key.properties`) at the repo root. Ensure it and its keystore exist before building a release — without them the release signing config is empty and the APK cannot be published/installed. Never commit them or their passwords.
- `gh` is authenticated for the repo (`gh auth status`) and `adb` sees the phone (`adb devices -l`).

### 1. Build the release APK

```bash
./gradlew :app:assembleRelease
```

This runs `minifyReleaseWithR8`, resource shrinking and `lintVitalRelease`.

`app/build.gradle.kts` enables ABI splits with a universal APK; the distributable file is the universal one:

- `app/build/outputs/apk/release/app-universal-release.apk` (plus per-ABI `app-<abi>-release.apk` files)

### 2. Verify the APK signature

```bash
APKSIGNER=$(ls -d ~/Android/Sdk/build-tools/*/apksigner | sort -V | tail -1)
"$APKSIGNER" verify --print-certs app/build/outputs/apk/release/app-universal-release.apk | grep -E "certificate SHA-256|DN"
```

### 3. Stage the release asset

Match the existing naming (`kestrel-<version>.apk`, no `-release` suffix):

```bash
VERSION=1.0.0    # versionName from app/build.gradle.kts
mkdir -p dist
cp app/build/outputs/apk/release/app-universal-release.apk "dist/kestrel-${VERSION}.apk"
```

### 4. Tag and publish the GitHub Release

Inspect what changed since the previous release tag so the notes summarise the delta honestly. This repo carries old upstream tags, so confirm the previous Kestrel release from `gh release list -L 5` rather than assuming the newest git tag:

```bash
PREV=v1.0.0     # previous Kestrel release tag (`gh release list -L 5`)
git log --oneline "${PREV}..HEAD"
```

Write the release notes to a temp file (e.g. `/tmp/opencode/release-notes-${VERSION}.md`). Kestrel notes start with `## Kestrel for Reddit <version>`, a short intro, and bulleted highlights, plus a `### Downloads` section listing `kestrel-${VERSION}.apk`.

Kestrel releases use `v`-prefixed tags and the title `Kestrel for Reddit <version>`:

```bash
TAG="v${VERSION}"
git tag "$TAG"
git push origin "$TAG"
gh release create "$TAG" \
  "dist/kestrel-${VERSION}.apk" \
  --title "Kestrel for Reddit ${VERSION}" \
  --notes-file "/tmp/opencode/release-notes-${VERSION}.md" \
  --latest
```

Verify the release and its asset (`isLatest` is not a valid `--json` field):

```bash
gh release view "$TAG" --json tagName,name,isPrerelease,isDraft,publishedAt,url,assets
gh release list -L 3
```

### 5. Install the R8 release on the Pixel phone

Discover the serial from `adb devices -l` by model (`Pixel_9`) — serials change between sessions. The release package id is `xyz.draumaz.kestrel` and the launcher activity is `xyz.draumaz.kestrel/.MainActivity`:

```bash
PIXEL=adb-52220DLAQ001KK-Yiyw5t._adb-tls-connect._tcp

adb -s "$PIXEL" install -r "dist/kestrel-${VERSION}.apk"
adb -s "$PIXEL" shell am start -n xyz.draumaz.kestrel/.MainActivity
adb -s "$PIXEL" shell dumpsys package xyz.draumaz.kestrel | grep -m2 -E "versionCode|versionName"
```

Confirm on the device:

- Install prints `Success`.
- `dumpsys package` shows the new `versionCode` and `versionName` (no `-debug` suffix).
- The app launches (`pidof xyz.draumaz.kestrel` non-empty) and R8 output renders correctly before announcing success.

### 6. Commit follow-up docs

If this skill or other docs were edited after tagging, commit and push them on `main` without moving the release tag. Keep `dist/` untracked/uncommitted (build artifact).

### Gotchas

- Release builds are minified + shrunk; verify R8 output on device (launch and check logcat) before announcing success.
- `app` debug builds use package id `xyz.draumaz.kestrel.debug`; release uses `xyz.draumaz.kestrel`. Installing release with `-r` replaces the user's release copy, not the debug copy.
- Never commit `keystore.properties`, `key.properties`, `.jks` or passwords; they are gitignored for a reason.
