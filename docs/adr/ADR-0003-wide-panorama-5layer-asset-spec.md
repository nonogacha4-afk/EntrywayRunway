# ADR-0003: 5-Layer Wide Panorama (`1500×1000`) Asset & Sun-Free Weather Contract

- **Status**: Accepted (`v4.9.0` – `v4.12.1`)
- **Context**: Static baked-in suns clashed with dynamic cloudy/rainy/snowy weather states, `1:1` stages had limited horizontal drag room, and `5 × 2100×1400` RGBA textures inflated GPU memory bandwidth (~59 MB/frame) on mid-range phones.

## Decision
1. **Sun-Free `L0` + Shared `L0.5` Weather Object**: `L0` sky drawables MUST contain sky and clouds only with no baked-in sun. Weather symbols (`doodle_sky_sun`, `doodle_sky_cloud`, `doodle_sky_rain`, `doodle_sky_snow`) live on `L0.5` with animated weather state.
2. **Optional 5th Mid-Distant Layer (`L1.5`)**: Themes may define `MultiplaneDioramaSpec.midDistantDrawable` (`0.90x` parallax) using isolated transparent-background objects with NO continuous ground strip so `L1` and `L2` never collide visually.
3. **Texture Budget & Pure Math Invariant**: Wide `1.5:1` multiplane WebPs use `1500×1000` (`51%` less GPU bandwidth than `2100×1400` at matching crispness on 1080p–1440p phones), and pan travel is strictly bounded by `DioramaMath.computeMaxLayerShiftPx` + `DioramaMath.computePanBasePx` (verified by `DioramaMathTest`) so layers never expose empty background edges.

## Consequences
- Smooth horizontal parallax exploration with zero edge tearing, unified weather responsiveness across all 4 states, and low GPU memory pressure.
