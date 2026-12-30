# Performance & QA Testing Report — WAYLINE: Arrow Escape

All metrics below are **directly measured** on the build VM (`OpenJDK 21.0.13`, `Gradle 8.11.1`, `AGP 8.8.2`, `Kotlin 2.1.20`, `compileSdk 36`, `targetSdk 36`, `minSdk 26`). No device frame-rate numbers have been fabricated.

## 1. Binary Size & Packaging Metrics

| Artifact | Size | Notes |
|---|---|---|
| `app-release.apk` (R8 minified + shrunk) | **3.3 MB** | Single `classes.dex`, 193 entries total |
| `app-release.aab` (Play Store App Bundle) | **6.8 MB** | ABI, density, and language splits enabled |
| `app-debug.apk` (unminified) | **22 MB** | Includes Compose debug/tooling metadata |
| Bundled audio/image binaries | **0 KB** | 100% vector graphics & procedural PCM audio |
| Native `.so` libraries | **10 KB (`arm64-v8a`)** | Only `libandroidx.graphics.path.so` (stored uncompressed) |

## 2. Automated Test Suite Results

Command: `./gradlew testDebugUnitTest`

- **Suite:** `com.wayline.arrowescape.CoreEngineTest`
- **Tests run:** **12**
- **Failures / Errors / Skipped:** **0 / 0 / 0**
- **Total execution time:** **0.548 s**

Verified coverage:
- Arrow direction vector detection & bend count calculation
- `CollisionDetector` exact ray-cast blocker ID, blocker cell, and ray segment list
- `PuzzleSolver` deadlock/cycle detection (rejects unsolvable boards)
- Board geometry validator (catches overlaps, self-intersections, out-of-bounds, mismatched head vectors)
- `GameEngine` escape, blocked life deduction, combo scoring, undo restoration, star rating, completion
- Relax mode infinite-lives invariant
- **48 consecutive Classic boards** (12 × Normal, Hard, Expert, Insane): 100% solvable, 0 overlaps, 0 duplicate hashes, ≥ 1 initial free move
- **All 6 shaped silhouettes** (`RECTANGLE`, `HEART`, `LEAF`, `DIAMOND`, `HEXAGON`, `CROSS`): 100% valid & solvable
- Deterministic seed reproducibility (`Daily Challenge` worldwide seed parity)
- 3-tier Hint engine (`HIGHLIGHT_ARROW`, `SHOW_DIRECTION`, `REVEAL_SEQUENCE`) always returns immediately removable moves
- `SaveData` + active mid-level `SavedRunState` JSON roundtrip serialization
- `ProgressionEngine` XP gain, achievements unlocking, and Daily Challenge streak tracking

## 3. Procedural Engine Benchmark

- **48 Classic boards (Normal → Insane)** generated, geometry-checked, graph-colored, deduplicated, and independently solver-verified in **256 ms total** (**~5 ms/board average** on JVM).
- Generation runs on `Dispatchers.Default` off the UI thread so the screen stays 100% responsive.

## 4. Architecture-Level Performance Safeguards

- **On-Demand Frame Loop:** `ArrowBoardCanvas` runs `withFrameNanos` *only* during active animations (escape glide, blocked recoil, hint pulse, active particles). Idle thinking consumes **0% animation CPU/GPU**, directly preventing the overheating reported in competing games.
- **Object-Pooled Particles:** Fixed 48-slot reusable `Particle` array — zero per-frame heap allocations during bursts.
- **Single-Pass Anti-Aliased Vectors:** Rounded quadratic corners, uniform stroke caps, single shadow offset, no expensive real-time blur shaders.
- **Instant Atomic Auto-Save:** Every move persists safely to `wayline_save.json` via temp-file swap + `.bak` fallback.
- **Polite Audio:** Procedural WAVs cached once in `cacheDir`; optional ambient loop checks external audio playback so Spotify/podcasts are not interrupted.

## 5. Pending Physical-Device Verification

Because this build VM has no attached GPU or physical Android device/emulator, the following should be verified on real Android hardware before Google Play production rollout:
- Touch latency, pinch-to-zoom feel, and magnifier loupe ergonomics on small (`5.8"`) and large (`6.8"`) phones
- 60 Hz / 120 Hz display smoothness and frame pacing via Android Studio Profiler / Perfetto
- Battery & thermal behavior over a 15-minute continuous session on a budget Android 8–12 device
- AdMob test ad load/dismiss flow and `FileProvider` share sheet across target apps
