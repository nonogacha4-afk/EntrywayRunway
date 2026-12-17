# ADR-0001: Multiplane Registration, BlendMode.DstIn Feathering, and L4 Split Drop

- **Status**: Accepted (`v4.9.0` – `v4.11.2`)
- **Context**: Independently scaling or tilting 2.5D multiplane layers (`rotationX`/`rotationY`, per-layer scale multipliers, or vertical breath stretching) caused hillside seams to tear apart and foreground leaves to double-ghost. Adding an opaque cream bottom overlay later washed out cutout feet in multi-character (`GROUP` / `GROWTH`) mode, while translating the entire `L4` image downward pulled top corner tree leaves into the sky.

## Decision
1. **Unified Registration**: All multiplane layers (`L0`, `L0.5`, `L1`, `L1.5`, `L2`, `L4`) MUST share identical `.requiredSize(width = panoW, height = panoH)`, `ContentScale.Fit`, `baseScale`, and `translationY = centerShiftY`, with **zero per-layer `rotationX`/`rotationY`**.
2. **Alpha Feathering Only (`BlendMode.DstIn`)**: Soft transitions at the top/bottom stage edges in Normal mode MUST use `CompositingStrategy.Offscreen` + `BlendMode.DstIn` applied ONLY to the backdrop (`L0..L2` / `bgRes`) and `L4` — **NEVER** draw an opaque white/cream overlay on top of the `L3` Cutout Hero layer.
3. **Top-Anchored L4 Grass Drop**: Because `L4` combines top overhanging corners (0%–24%) and bottom grass/props (76%–100%) separated by an empty transparent middle band, multi-character mode (`GROUP` / `GROWTH`) MUST split drawing at `splitY = size.height * 0.45f`, keeping top overhangs fixed while translating only the bottom portion downward (`DioramaMath.computeL4DropPx`).

## Consequences
- Zero seam separation during panning, zero character washout, and unobstructed full-body visibility when 3–5 cutouts appear together.
