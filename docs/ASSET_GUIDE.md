# Optional External Asset Guide — WAYLINE: Arrow Escape

The game is **100% playable out of the box** using crisp, DPI-independent vector graphics and procedurally synthesized audio (no external binary files are required to build or ship).

If you later want to upgrade specific polish elements with bespoke studio art or audio, drop files into the matching folders under `raw_assets/` and wire them in via Android `res/`.

## Folder Structure

- `raw_assets/icons/` — App store & adaptive launcher artwork
- `raw_assets/audio/sfx/` — Optional studio foley sound effects
- `raw_assets/audio/music/` — Optional ambient background loops
- `raw_assets/fonts/` — Optional licensed display/body font files
- `raw_assets/store/` — Google Play Console listing graphics (not bundled in APK)

## Recommended Assets & Play Store Specs

| Asset | Folder | Format & Size | Quality / Style Notes | Good Sources |
|---|---|---|---|---|
| **App Icon (Master)** | `raw_assets/icons/` | PNG, `1024×1024` (or SVG) | Clean single geometric arrow motif, no tiny text, 20% safe margin | Figma / Affinity Designer / Canva |
| **Play Store Icon** | `raw_assets/store/` | PNG, `512×512`, 32-bit, no alpha | Export from master icon, < 1 MB | Exported from master |
| **Feature Graphic** | `raw_assets/store/` | PNG/JPG, `1024×500` | Studio Classic & Midnight Neon split showcase + "WAYLINE" wordmark | Figma / Photoshop |
| **Phone Screenshots (4–8)** | `raw_assets/store/` | PNG, `1080×2400` (9:20) | Gameplay, Daily Challenge, Theme Gallery, Level Complete card | Captured from real Android device |
| **SFX: Arrow Tap / Release** | `raw_assets/audio/sfx/` | `.ogg` or `.wav`, 44.1 kHz mono, < 150 ms | Soft wooden/glass marimba pluck | Kenney.nl (CC0), Freesound.org |
| **SFX: Arrow Whoosh** | `raw_assets/audio/sfx/` | `.ogg`, 44.1 kHz mono, < 250 ms | Airy soft slide swoosh | Freesound.org, Sonniss |
| **SFX: Blocked Thud** | `raw_assets/audio/sfx/` | `.ogg`, 44.1 kHz mono, < 200 ms | Gentle low muted bump (never harsh!) | Kenney.nl, Freesound.org |
| **BGM: Calm Ambient Loop** | `raw_assets/audio/music/` | `.ogg`, 44.1 kHz stereo, 64–96 kbps, 60–120s seamless loop | Minimalist lo-fi synth / Rhodes pad, < 1.2 MB | Pixabay Audio, OpenGameArt, Incompetech |
| **Display Font** | `raw_assets/fonts/` | `.ttf` / `.otf` (SIL OFL) | Geometric sans (`Space Grotesk`, `Plus Jakarta Sans`, or `Outfit`) | Google Fonts (free commercial license) |

> **Important Licensing Tip:** Only use assets explicitly licensed for commercial mobile apps (CC0, SIL OFL, or purchased commercial license). Keep license receipts in `raw_assets/LICENSES.md`.
