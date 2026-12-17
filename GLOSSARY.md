# EntrywayRunway Domain & Architecture Glossary

Shared vocabulary across code, ADRs, and AI agent navigation.

## Domain Terms
- **Diorama Stage (`SeasonalArtwallStage`)**: Top hero illustration stage on the Calendar tab supporting Normal (`작게 보기`, collapsed) and Expanded (`크게 보기`, full-bleed 2.5D) states.
- **Multiplane Layers (`L0`..`L5`)**:
  - `L0` (`farSkyDrawable`): Distant sun-free sky + paper texture (`0.68x`–`0.72x` parallax).
  - `L0.5`: Independent weather sky object (`sun`, `cloud`, `rain`, `snow`) drawn between `L0` and `L1` (`0.74x`–`0.80x`).
  - `L1` (`distantHillsDrawable`): Far horizon, hills, lighthouse, or distant island (`0.80x`–`0.86x`).
  - `L1.5` (`midDistantDrawable`, optional): Isolated mid-distant sea/sky objects (e.g., sailboats, buoy, seagulls in `doodle_beach`) with zero ground strip (`0.90x`).
  - `L2` (`midPathDrawable`): Midground stage surface where cutout characters stand (`1.00x`).
  - `L3` (**Cutout Hero** / `PaperDollStand`): Child outfit cutout(s) rendered between `L2` and `L4` (`SINGLE`, `GROUP`, `GROWTH`, or `Parade`).
  - `L4` (`nearForegroundDrawable`): Top corner overhangs (leaves/bunting) above `y = 0.45f` + bottom foreground props/grass below `y = 0.45f` (`1.12x`–`1.14x`).
  - `L5` (**Weather Particles**): Tilt-reactive rain, snow, petals, or sunbeams (`WeatherParticleCanvas`).
- **Cutout**: Segmented foreground child outfit (`RMBG-1.4` INT8 ONNX, `BiRefNet-Lite` FP16 ONNX, Google ML Kit, or interactive `SAM 2.1` Hiera-Tiny).
- **Matte**: Normalized `[0f..1f]` foreground probability array produced before sticker border EDT (`MattePostProcessor`).
- **Runway (`RunwayScreen`)**: Magazine lookbook & chronological growth comparison tab (`Before/After Curtain`, `Height Ruler`, `Growth Film`, `Lookbook Contact Sheet`).
- **Parade**: Automated chronological playback of a month's cutouts on the Diorama Stage.

## Deep-Module Architecture Terms (Matt Pocock / `codebase-design`)
- **Module**: Any unit exposing an interface behind an implementation (`DioramaMath`, `MattePostProcessor`, `CalendarActions`, `RunwayPosterRenderer`, etc.).
- **Interface**: Everything a caller must know — parameters, invariants, threading, performance contract (`CalendarActions`, `RunwayActions`).
- **Seam**: The boundary where behavior or screen wiring can vary without modifying callers (`MainUiState` ↔ `MainApp` ↔ `CalendarActions`/`RunwayActions`).
- **Depth / Leverage**: Substantial behavior (`RunwayPosterRenderer`, `MattePostProcessor`, `DioramaMath`) behind a tiny call surface so callers and tests stay minimal.
