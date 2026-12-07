# KodaReel (`com.pmdeveloper.kodareel`) — Technical Specification

- **Package ID / Namespace:** `com.pmdeveloper.kodareel`
- **Target / Min SDK:** `targetSdk 36`, `compileSdk 34`, `minSdk 26`, `useLegacyPackaging = false` (16 KB compliant)
- **Monetization:**
  - Google Play Billing `8.0.0` INAPP: `kodareel_pro_lifetime` (**฿49** / `$1.49` US)
  - Google AdMob (`pub-9345246520898076`): App `ca-app-pub-9345246520898076~6268681717`, Rewarded `ca-app-pub-9345246520898076/3441665831` + UMP Consent
  - Free tier: 4 Film/Beauty Looks (`Natural Glow`, `Portra 400`, `Fuji Cool`, `Peach Glow`), 3 Frames (`Full Frame`, `Gallery Border`, `Cinema 2.39:1`), Skin Smoothing (`0–100%`), Soft Glow (`0–100%`), Film Grain (`0–100%`), Quartz Date Stamp, zero-watermark MP4 export.
  - Pro / 24h Rewarded Pass: `Super 8mm`, `VHS 90s`, `Cinema Teal`, `Noir B&W`, `35mm Sprocket`, `Polaroid Reel`.
- **Media3 GPU Pipeline:** `androidx.media3:media3-transformer:1.4.1` + `BaseGlShaderProgram` + GLSL ES 2.0 fragment shader running edge-preserving YCbCr bilateral skin smoothing, highlights glow, LUT grading, animated grain, and film frames on GPU while preserving audio, persisted via `MediaStore.Video.Media` (`Movies/KodaReel/`) and `KodaReelShareProvider`.
