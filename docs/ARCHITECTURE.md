# Architecture — WAYLINE: Arrow Escape

## Technology Choice

| Layer | Technology | Rationale |
|---|---|---|
| Language | **Kotlin 2.1.20** | Native Android speed, null-safety, coroutines, zero JNI/NDK 16 KB page-size risks |
| UI & Navigation | **Jetpack Compose (Material 3)** + Navigation Compose | Fluid modern UI, crisp typography, responsive safe areas, fast iteration |
| Board Renderer | **Custom Hardware-Accelerated Compose/Android Canvas** | Razor-sharp anti-aliased vector paths at any DPI, rounded caps, custom arrowheads, glow strokes, particle pooling, 0% idle CPU |
| Puzzle Engine | **Pure Kotlin (`core` package, zero Android deps)** | 100% unit-testable on JVM, fast deterministic reverse-construction generation + independent solver |
| Persistence | **Offline-First Atomic JSON (`kotlinx.serialization`)** | Instant read/write after every move, backup/export/import friendly, Android Auto Backup compatible |
| Audio & Haptics | **Procedural PCM Synthesizer (`AudioTrack` / `SoundPool`) + `VibrationEffect`** | Lightweight original pentatonic chimes, tactile clicks, ambient pad music, zero copyright issues, < 100 KB footprint |
| Monetization | **Modular `MonetizationManager` + Google AdMob SDK (test IDs)** | Frequency-capped, never interrupts active play, cleanly swappable to production IDs & Play Billing |
| Build & CI | **Gradle 8.11.1 + AGP 8.8.2 + `compileSdk 36` + GitHub Actions** | Outputs Debug APK, Release APK, and Play Store `.aab` bundle automatically |

## Module / Package Layout (`app/src/main/java/com/wayline/arrowescape/`)

```
core/
  model/        Grid models, Arrow, Direction, Point, GameMode, Difficulty, BoardState
  engine/       CollisionDetector (ray-cast blocker info), GameEngine (moves, undo, win/loss, scoring)
  generator/    SeededRng, PuzzleGenerator (reverse-construction + multi-bend paths + dedup)
  solver/       PuzzleSolver (independent solvability verifier, dependency depth, hints L1–L3, difficulty grader)
  difficulty/   DifficultyManager (Normal / Hard / Expert / Insane specs & level curve)
  progression/  ProgressionEngine (XP, player levels, streaks, achievements, daily/weekly missions, rewards)
  modes/        DailyChallengeManager, EventManager (seasonal limited-time collections)
  serialization/GameSerializer (Board & save state JSON codec)

data/
  SaveManager.kt        Atomic file persistence + export/import JSON + migration safety
  AppRepository.kt      StateFlow hub exposing player profile, progress, active run, settings

audio/
  ProceduralSoundEngine.kt  Synthesizes crisp chimes, slides, thuds, UI ticks, fanfare, & gentle ambient loop
  AudioManager.kt           Independent SFX/Music volumes, polite AudioFocus, mute toggles
  HapticsManager.kt         Tactile haptic patterns respecting user toggle & API level

monetization/
  AdConfig.kt               Official Google test AdMob IDs & frequency cap policy
  MonetizationManager.kt    Modular interface + AdMob/Offline implementation (never blocks play)

social/
  ShareCardGenerator.kt     Renders high-res PNG shareable result cards (score, grid silhouette, streak)
  ShareManager.kt           Android FileProvider share sheet helper
  OnlineServices.kt         Modular Leaderboard & CloudSyncProvider interfaces (Play Games ready)

ui/
  theme/        6 full visual themes (Studio Classic, Midnight Neon, Minimal White, Ocean Blue, Sunset, Cyber Glow)
  components/   Shared tactile UI primitives, WAYLINE brand mark, heart bar, pill badges, progress bars
  board/        High-performance ArrowBoardCanvas (pinch/zoom/pan, touch-down halo, exit animation, blocker laser, pooled particles, reduced-motion)
  navigation/   Screen routes & smooth animated transitions
  screens/      Splash, Onboarding, MainMenu, GameModes, LevelSelect, Gameplay, Pause, LevelComplete,
                DailyChallenge, EventMode, Themes, Achievements, Leaderboards, Statistics,
                RewardCenter, Profile, Settings

viewmodel/
  GameViewModel.kt          Coordinates active puzzle session, timer, hints L1–L3, undo, animations, auto-save
  AppViewModel.kt           Global progression, modes, themes, settings, daily/mission claims
```

## Reverse-Construction Puzzle Algorithm

1. **Empty Board Init:** Create `W × H` occupancy grid with deterministic `SeededRng(seed)`.
2. **Reverse Insertion Order:** Repeatedly choose an unoccupied cell `head` and an exit direction `dir ∈ {UP, RIGHT, DOWN, LEFT}` such that the **exit ray from `head` along `dir` does not collide with any currently placed arrow**.
3. **Self-Avoiding Multi-Bend Body Growth:** Grow the arrow backward from `head` (opposite of `dir` for the first segment, then allowed 90° turns with difficulty-tuned bend probability) through unoccupied cells without crossing itself or existing arrows.
4. **Blocking Guarantee:** Favor placing arrows whose **body** intersects the future exit rays of *later* inserted arrows (earlier in play order) to produce true interlocking dependency chains rather than trivial independent sticks.
5. **Reverse & Independent Verification:** Reverse the insertion list to get a guaranteed valid escape order, then run `PuzzleSolver.verify(board)` independently to confirm:
   - 100% of arrows escape with zero deadlocks.
   - At least one valid move exists at every step.
   - Measure `minInitialMoves`, `maxDependencyDepth`, `totalBends`, and `deadlockFree`.
   - Reject/retry or upgrade if below the target difficulty band.
6. **Canonical Signature Deduplication:** Compute a normalized string hash of arrow polylines to guarantee unique puzzles across levels and modes.
