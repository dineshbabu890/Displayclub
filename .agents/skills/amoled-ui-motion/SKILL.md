---
name: amoled-ui-motion
description: Pure #000000 AMOLED Jetpack Compose design system, hairline borders, crisp typography, 120 Hz spring motion, and Fold 8 Cover vs Inner adaptive layouts.
---

# AMOLED UI & Motion

Use this skill whenever building or modifying Jetpack Compose UI, theme tokens, navigation, calibration patterns, or animations.

## Pure AMOLED Palette
- **Canvas background:** `#000000` (true black — pixels physically off)
- **Elevated / card surface:** `#000000` or `#060606` with `0.5.dp`–`1.dp` hairline border `#1F1F1F` (never flat grey surface washes like `#1E1E1E` or `#252525`).
- **Primary text:** `#F5F5F5` (crisp off-white, comfortable on OLED)
- **Secondary text:** `#8E8E93`
- **Disabled / muted text:** `#48484A`
- **Accent:** Clean technical cyan-blue `#38BDF8` (with warm amber `#F59E0B` for caution/10s countdown and rose `#FB7185` for Panic Reset / error).
- **Channel indicators:** R `#FF453A`, G `#30D158`, B `#0A84FF`.

## 120 Hz Motion Rules
- Use Compose `spring()` with crisp damping for panel transitions, sheet drags, and toggles:
  - Interactive sliders & tabs: `spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)`
  - Quick state snaps: `spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)`
- Never use bouncy overshoots on calibration controls or countdown timers.
- Keep live slider scrubbing allocation-light: compute matrix on value change and send Binder `transact` asynchronously via a conflated channel/StateFlow so 120 Hz UI frames never block on IPC.

## Fold 8 Adaptive Layout
- Detect active panel width via `LocalConfiguration.current.screenWidthDp` and `FoldPanelClassifier`:
  - **Cover (~5.5", narrower width, `< 600.dp`):** Compact single-column layout, sticky bottom bypass/compare bar, concise tab labels.
  - **Inner (~7.6", unfolded, `>= 600.dp`):** Spacious two-pane studio layout — live sliders & controls on the left, live preview / calibration patterns / matrix readout on the right.
- Swipeable full-screen calibration pattern sheet must render **true `#000000`** for near-black clipping bars (`0%`–`10%` luminance steps) and support press-and-hold **Bypass to Stock** comparison.
