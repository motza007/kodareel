# KodaReel — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.kodareel` (v1.0.0, `versionCode 1`, `targetSdk 36`, `compileSdk 34`, `minSdk 26`)
- **Signing Keystore:** `kodareel-release-upload.jks` (`alias: upload_key`, SHA-256 `E6:54:7A:5B:F5:B3:F6:1B:25:F0:91:AE:AA:24:14:FA:F7:21:90:00:E5:2B:97:13:DF:3D:A1:5A:B5:64:27:69`)
- **Privacy Policy Gist:** `https://gist.github.com/motza007/fcbdcfc66e2f9c22ea50831d70b64287`

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostReelLogicTest`):** `4 / 4 PASSED` (all 8 `VideoLook` + 5 `VideoFrame` bilingual metadata checks, skin/glow/grain `[0..1]` clamping & quartz date sanitization, Free vs Pro/24h gating, and duration formatter).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease --no-daemon`):**
   - `BUILD SUCCESSFUL` in `1m 12s` (R8 minified + resource shrinking + `androidx.media3:media3-transformer:1.4.1` + `media3-effect:1.4.1` GPU GLSL skin smoothing & retro film frames + Google Play Billing `8.0.0` `kodareel_pro_lifetime` **฿49** + AdMob Rewarded `ca-app-pub-9345246520898076/3441665831` + UMP Consent + `MediaStore` MP4 export).
   - `release_out/kodareel-release.aab`: `6,280,907` bytes (`jarsigner -verify` exit 0).
   - `release_out/kodareel-release.apk`: `3,514,220` bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Visual Assets Inspection:** Inspected `playstore_assets/icon_512.png`, `playstore_assets/feature_graphic_1024x500.png`, and `playstore_assets/screen_01_th.png` (2.5D translucent frosted glass clapboard & lens icon, zero text on icon, rose-champagne Satin Slab Play Store graphics).
4. **Device Push (`220333QAG`, `adb-fae1903e-lAK3vV._adb-tls-connect._tcp`):**
   - `adb push` of `kodareel-release.apk` (`3,514,220` bytes) succeeded; MIUI USB-install verification prompt awaits device unlock / user confirmation on the attached handset.
