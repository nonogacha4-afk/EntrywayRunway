# ADR-0002: Draw-Phase Tilt/Motion Reads and On-Demand 1-Frame Stage Capture

- **Status**: Accepted (`v4.12.1`)
- **Context**: Real-device profiling revealed severe frame drops because `rememberTiltParallax()` was read directly in `CalendarScreen` composition, forcing all 31 `CalendarDayCell`s, the stage, and 6 infinite animations to recompose 50–100 times/second. Simultaneously, `stageCaptureLayer.record` recorded every frame continuously, and expanded-mode layers ran redundant GPU blurs and offscreen `DstIn` passes.

## Decision
1. **Strict Draw-Phase Reads**: Pass `tiltState: State<Offset>` (updated at `SENSOR_DELAY_UI` with a `0.004f` tremor deadzone) and `animateFloatAsState` / `rememberInfiniteTransition` `State<Float>` objects into composables, and call `.value` **ONLY inside `Modifier.graphicsLayer { ... }` lambdas** — NEVER in `@Composable` body scope.
2. **On-Demand Stage Export Recording**: Wrap `stageCaptureLayer.record { ... }` ONLY while `isCapturingStage == true`, toggled transiently inside `exportCurrentExpandedStage` across two `withFrameNanos { }` ticks in a `try/finally` block.
3. **Expanded Fast Path**: Disable `bgEdgeFeatherMod` (`Offscreen` FBO) and `L1`/`L4` GPU blurs whenever `expandProgress >= 0.98f` / in Expanded mode so pan gestures run in a single hardware pass at 60fps.

## Consequences
- 0 sensor-triggered recompositions across the calendar grid and 2.5D stage, 0% idle offscreen capture overhead, and intact pixel-accurate gallery PNG exports.
