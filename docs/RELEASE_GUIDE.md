# Play Store Release & External Configuration Guide

Everything in **WAYLINE: Arrow Escape** builds cleanly out of the box with zero secrets. Before publishing to the Google Play Store, complete these external steps:

## 1. Create an Upload Keystore (Run Locally — Never Commit!)

```bash
keytool -genkeypair -v \
  -keystore wayline-upload.jks \
  -alias wayline-upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Store `wayline-upload.jks` safely outside the repository and either:
- Copy `keystore.properties.example` → `keystore.properties` for local builds, **OR**
- Add these GitHub Actions repository secrets:
  - `KEYSTORE_BASE64` (`base64 -w0 wayline-upload.jks`)
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`

## 2. Production AdMob IDs (Optional)

By default, debug & preview builds use **official Google AdMob test IDs**:
- App ID: `ca-app-pub-3940256099942544~3347511713`
- Rewarded: `ca-app-pub-3940256099942544/5224354917`
- Interstitial: `ca-app-pub-3940256099942544/1033173712`

Before production launch, create your AdMob app and pass `ADMOB_APP_ID`, `ADMOB_REWARDED_ID`, and `ADMOB_INTERSTITIAL_ID` via Gradle properties or GitHub Secrets.

## 3. Google Play Billing & Play Games Services (Optional External Services)

- **Remove Ads IAP:** Hook `WaylineViewModel.purchaseRemoveAdsMock()` into Google Play Billing Library v7+ (`BillingClient`) with a non-consumable product ID (e.g. `remove_ads_once`).
- **Cloud Sync & Global Leaderboards:** Implement `OnlineServicesProvider` (`social/ShareAndOnline.kt`) with Google Play Games Services v2 once your Play Console app signature SHA-1/SHA-256 is registered.

## 4. Play Console Checklist

- Upload the signed `app/build/outputs/bundle/release/app-release.aab` (targets API 36, minSdk 26 / Android 8.0+).
- Add store icon (`512×512` PNG), feature graphic (`1024×500`), 4–8 phone screenshots (`1080×2400`), privacy policy URL, and Data Safety declaration (reflecting AdMob SDK usage if enabled).
