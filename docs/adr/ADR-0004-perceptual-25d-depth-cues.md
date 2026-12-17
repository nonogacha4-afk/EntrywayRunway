# ADR-0004: Perceptual 2.5D Depth-Cue Rules (Occlusion, Nested Ground Contact, and Cast Shadows)

- **Status**: Accepted (`v4.12.2+`)
- **Context**: Empirical side-by-side testing between `doodle` (Meadow) and `doodle_beach` (Beach) demonstrated noticeably stronger 2.5D depth in Meadow even though Beach had an extra parallax layer (`L1.5`). Visual analysis showed Meadow's `L4` foreground grass spans 100% across the bottom edge at the cutout's ankle height, whereas Beach's `L4` left the center ~40% empty above a flat horizontal wooden boardwalk in `L2`.

## Research Basis
1. **Occlusion (`T-junction`) Supremacy — Cutting & Vishton (1995)**: Across Personal (`<2m`), Action (`2–30m`), and Vista (`>30m`) spaces, monocular occlusion (`T-junctions` where foreground contours cleanly terminate background object contours) is the single depth cue that retains near-maximal potency at all distances. Motion parallax reinforces depth in Action space (`2–30m`) but cannot compensate for missing foreground `T-junctions`.
2. **Ground Theory & Nested Contact Relations — Gibson (1950); Meng & Sedgwick (2001, 2002)**: Human spatial perception anchors object distance to a continuous ground surface through nested surface contacts. Spatial discontinuities (such as an abrupt horizontal divider or a gapped foreground lip) break integration with global scene depth and trigger the "floating paper sticker" artifact.
3. **Contact Shadows + Occlusion Lock — Kersten, Mamassian & Knill (1997); Madison et al. (2001)**: While `T-junctions` determine ordinal depth (in front vs behind), tight cast shadows and interreflection right beneath the feet encode metric ground contact, and shadow displacement strongly drives perceived 3D depth.
4. **2.5D Multiplane Continuity — Horry et al. (SIGGRAPH 1997); Shade et al. (SIGGRAPH 1998); Niklaus et al. (SIGGRAPH 2019)**: Convincing 2.5D pop-up dioramas pair continuous ground perspective with overlapping layered depth images (`LDI`) free of hard horizontal seams.

## Decision (4 Mandatory 2.5D Theme & Renderer Rules)
1. **Continuous Ankle-Height `L4` T-Junction Band**: Every multiplane theme's `L4` foreground MUST span `x = 0%..100%` along the bottom edge, rising to `y = 83%..89%` across the center walking zone (and `y = 74%..82%` at outer corners) so standing cutouts receive crisp ankle/shoe-level `T-junction` occlusion. In multi-character modes (`GROUP` / `GROWTH`), `CalendarDioramaStage` still drops only the bottom band via `DioramaMath.computeL4DropPx` (`ADR-0001`).
2. **Continuous Ground-Surface Gradient (`L2` -> `L4`)**: `L2` ground and `L4` foreground MUST share a continuous perspective density gradient without abrupt horizontal border isolation across the character's standing zone.
3. **Dual-Layer Contact Shadow (`PaperDollStand`)**: Cutout characters MUST render a tight, darker **Core Contact AO Shadow** hugging the soles layered over a softer, wider **Diffuse Cast Shadow**, driven in the draw phase (`Modifier.graphicsLayer`) with subtle inverse horizontal shift from `tiltState.value.x` (`ADR-0002` compliant, zero recomposition).
4. **Depth-Cue Alignment Across Distance Zones**: Maintain consistent parallax + aerial contrast from Vista to Personal space: `L0` (`0.25x` sky, sun-free) -> `L1` (`0.50x` muted distant horizon) -> `L1.5` (`0.90x` mid-distant floating props) -> `L2` (`1.00x` ground) -> `L3` (`1.00x` cutout + dual contact shadow) -> `L4` (`1.45x` screen-space parallax or `1.14x` pan multiplier in high-contrast sharp foreground).

## Consequences
- Every 2.5D theme achieves Meadow-grade or higher perceived depth without increasing GPU memory bandwidth (`1500×1000` WebP budget from `ADR-0003` unchanged) or breaking draw-phase 60fps performance (`ADR-0002`).
