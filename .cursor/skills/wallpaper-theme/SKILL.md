---
name: wallpaper-theme
description: >-
  MAD Launcher wallpaper theme matcher. Use when changing WallpaperColorExtractor,
  wallpaper palette, wallpaper colors, theme matching, or how MAD colors follow
  the wallpaper image.
---

# Wallpaper theme

The matcher is approved. It colors MAD from the large areas of the wallpaper. Do not retune it unless a real wallpaper looks wrong.

Code: `app/src/main/java/com/madlauncher/data/WallpaperColorExtractor.kt`. `MadTheme.resolve` uses it only when the palette is Wallpaper. The MAD accent does not replace those colors.

## What each surface is

- Background: the largest region.
- Card: the other hue in the picture. Pick the region at least 8% of the image whose OKLab a/b is farthest from the background. Lightness does not decide this. The next-largest cluster is often just another shade of the same color.
- Buttons: the most chromatic region that covers part of the picture. On a neutral image (every region chroma under 0.04), buttons stay the ground color.
- Day or night: mean sRGB relative luminance under 0.18 is dark. Do not use OKLab lightness. Saturated blue reads darker than the scene, so a bright sky would become night.

Regions under 8% are specks (flowers, window lights, neon dots) and must not paint a surface.

`toPalette` keeps each region's hue and only slides lightness into a readable window. Neutral images cap chroma at 0.02 so pencil, black-and-white, and line art stay gray.

## Do not

- Average every pixel. A balanced landscape turns gray and only a small accent still looks like the picture.
- Stamp `settings.accentColor` onto primary or accent.
- Crush chroma so hard that sky, grass, and water become the same gray.
- Merge clusters farther apart than 0.07 in OKLab. A wider merge mixes the forest into the sky.

## Lock

`WallpaperStyleSheetTest` and `WallpaperAccentContractTest` are the approval. The sheet is one cottage in 16 styles, stored as little-endian ARGB in `app/src/test/resources/wallpaper-styles.bin`. The label pill at the top of each cell is not part of the scene.

```powershell
.\gradlew.bat :app:testLauncherDebugUnitTest --tests com.madlauncher.data.WallpaperStyleSheetTest --tests com.madlauncher.data.WallpaperAccentContractTest --offline
```

A failure means the theme no longer follows the picture. Change a threshold only for a wallpaper Mike says looks wrong, and add that case to the tests.
