# Apple Natural Premium — DisplayClub preset specification

## Intent
A premium, moderately rich, neutral-looking everyday presentation inspired by Apple's restrained display character. This is an appearance preset, not an Apple calibration.

## Starter values
| Parameter | Value |
|---|---:|
| Colour temperature | 6500 K |
| Red / Green / Blue gain | 1.000 / 1.000 / 1.000 |
| Saturation | 1.020 |
| Luminance weighting | Rec. 709 |
| Contrast | 1.000 |
| Black-floor lock | Enabled |
| Samsung Vividness | Step 0 |
| Panel target | Both |

## Why these values
- Neutral RGB gains avoid baking an unmeasured tint into the profile.
- A very small 2% saturation lift gives a restrained richness rather than the stronger 4% lift in Natural Vivid.
- Samsung Vividness is set to 0 to avoid stacking an additional vendor-side saturation adjustment on top of the matrix.
- Contrast remains 1.00 so this profile does not unintentionally scale highlights or alter the tone curve.
- The same preset targets both panels for a consistent starting point, but inner and cover panels may still differ physically.

## Important limitations
The SurfaceFlinger 4x4 matrix is a global transform. It does not:
- create a P3 gamut or perform ICC/Android colour-space management;
- distinguish sRGB from Display P3 content;
- implement Apple's spectral calibration or Apple CMF;
- measure or correct the Fold 8 panel's actual white point, grayscale, primaries, gamma/EOTF, or uniformity;
- reproduce True Tone's ambient-light adaptation.

Do not describe the result as Apple-accurate or D65-calibrated without measurements.

## Recommended comparison procedure
1. Keep Samsung's display mode fixed while comparing profiles.
2. Turn off Eye comfort shield, Adaptive colour tone, Extra dim, and other dynamic colour/brightness adjustments during evaluation.
3. Use the same brightness level and the same test images/video.
4. Compare neutral greys and white, natural skin tones, saturated red/green/blue, and shadow detail.
5. If possible, measure both panels with a spectroradiometer or colorimeter and tune each panel separately from measured data.
6. If 1.02 looks too restrained on the user's panel, compare 1.03 as a separate copy rather than silently changing the factory preset.
