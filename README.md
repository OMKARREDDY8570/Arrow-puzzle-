# WAYLINE: Arrow Escape

An original, offline-first, high-performance Android arrow escape puzzle game built with **Kotlin**, **Jetpack Compose**, and a custom **GPU-accelerated vector Canvas engine**.

> *Clear the flow. Master the grid.*

## Highlights

- **Guaranteed-Solvable Procedural Engine:** Deterministic **reverse-construction** generator with multi-bend arrows, blocking-ray affinity, canonical deduplication, and an **independent topological solver** verifying every board.
- **Shaped Silhouette Puzzles:** Seamless mix of classic rectangular grids and sculpted **Heart, Leaf, Diamond, Hexagon, and Cross** silhouette puzzles.
- **Precision Magnifier Loupe & `#` Sightline Guides:** Hold/slide on dense boards for a crisp **2.25× circular vector magnifier loupe** above your thumb (eliminating accidental heart-loss mis-taps), pinch-to-zoom (`0.75×`–`3.2×`), double-tap reset, and toggle dashed exit sightlines.
- **Snake-Escape Physics & Tactile Feedback:** Arrows smoothly glide along their own rounded bends off the grid with pooled burst particles, blocker laser ray tracing, ascending pentatonic chimes, and crisp haptic patterns.
- **6 Game Modes:** Classic (Normal / Hard / Expert / Insane), Daily Challenge (deterministic worldwide seed + streaks), Time Attack, Endless, Relax (∞ lives, no timer), and Seasonal Events.
- **6 Visual Themes + Colorblind High Contrast:** Studio Classic, Midnight Neon, Minimal White, Ocean Blue, Sunset, Cyber Glow, and Okabe-Ito high-contrast palette.
- **Progression & Retention:** Player XP & levels, 12 achievements, daily login rewards, daily/weekly missions, persistent level stopwatch personal bests, and shareable high-res PNG result cards.
- **Offline-First & Transferable:** Atomic auto-save after every move, Android Auto Backup rules, and copy/paste JSON save backup for device transfers.
- **Fair Modular Monetization:** Official Google AdMob test IDs wired behind `MonetizationManager` with strict frequency caps and zero ads during active gameplay.

## Quick Build

```bash
# Run unit tests (solver, generator, shapes, hints, serialization, progression)
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Release APK & Play Store App Bundle (.aab)
./gradlew assembleRelease bundleRelease
```

### Outputs
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`
- Play Store AAB: `app/build/outputs/bundle/release/app-release.aab`

## Documentation

- [Competitor Analysis & Design Differentiation](docs/COMPETITOR_ANALYSIS.md)
- [Technical Architecture](docs/ARCHITECTURE.md)
- [Performance & QA Testing Report](docs/PERFORMANCE_REPORT.md)
- [Optional Asset Upgrade Guide](docs/ASSET_GUIDE.md)
- [Play Store Release & Signing Guide](docs/RELEASE_GUIDE.md)

## Requirements

- Android 8.0+ (`minSdk 26`), targeting Android 16 (`compileSdk 36` / `targetSdk 36`)
- JDK 17+ / Gradle 8.11.1 (via included `./gradlew`)

## License & Originality

All game code, branding, procedural audio synthesis, and geometric vector art are original to WAYLINE: Arrow Escape. No proprietary third-party game assets or secrets are included.
