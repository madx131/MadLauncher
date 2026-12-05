---
name: bit-art-styles
description: >-
  MAD Launcher 8-bit, 16-bit, 32-bit, and 64-bit look training. Use when changing
  MadLookId bit styles, bit previews, stepped or chamfer icon shapes, menu shapes,
  or how pixel styles differ from Paper, Glass, Signal, Ink, Shelf, and Bloom.
---

# Bit art styles

The four bit looks are one ladder. Each step has more pixels and softer edges than the one before it. Colors stay the user's palette. Do not copy reference pictures, characters, or stock art into the app.

## Ladder

- **8-bit:** biggest pixels, flat color, square icons, square menu, thick hard outline. No dither, no shadow, no rounded corner.
- **16-bit:** still large pixels. Stair-step corners (`IconShapeId.STEPPED`, `MenuShapeId.STEPPED`). Dither is a checker of two nearby colors, not a blur. Hard outline. No anti-aliased curve.
- **32-bit:** smaller pixels and simple shading (a light half and a dark half). Cut corners (`IconShapeId.CHAMFER`, `MenuShapeId.CHAMFER`). A short shadow is enough. Still no smooth curve.
- **64-bit:** the pixels are gone. Round icons, a large soft corner, a soft shadow, and no hard outline.

## Other looks, so the bit steps stay distinct

- Paper and Glass: squircle menu, squircle icons. Glass is see-through. Paper is a solid sheet.
- Signal: small sharp corner and a hexagon icon.
- Ink: square, hairline rows.
- Shelf: separate rounded cards.
- Bloom: large circles.

Each look ships a face in `res/font` (`mad_paper`, `mad_glass`, `mad_signal`, `mad_ink`, `mad_shelf`, `mad_bloom`, `mad_bit8`, `mad_bit16`, `mad_bit32`, `mad_bit64`). `fontChoice` picks System or one of those faces. Choosing a style sets `fontChoice` to that face. `lookTypeface()` draws the choice. 8-bit is Silkscreen, 16-bit is VT323. Licenses are SIL OFL in `assets/font-license-ofl.txt`.

`AppearanceSettings.withMadLook` sets the icon. `activeMenuShape()` sets the window until the user picks a menu shape. Widgets and the app drawer use `widgetShape` and `drawerShape` via `surfaceOutline`. Home pages are not shaped. `MenuShapeId.STYLE` means "follow the look."

## Where it lives

- Previews: `app/src/main/res/drawable-nodpi/look_preview_bit8.png` and bit16, bit32, bit64. Draw them with nearest-neighbor pixels. 64-bit is the only smooth picture.
- Chrome: `LookChrome.kt` (`menuOutline`, `lookSurface`, `lookCorner`).
- Search sheet: `ActionBox` uses `menuOutline` for the window and the field.
- Icon masks: `IconShapeGeometry.steppedPoints` and `chamferPoints`. Do not run those points through the rounded-corner smoother. On a window or a row the cut is capped at 12dp so labels stay inside. Icon masks stay at 22% of the icon.

## Do not

- Round a 16-bit or 32-bit corner. A radius slider may change Paper, Glass, Signal, and 64-bit. It must not turn a stair or a chamfer into a curve.
- Recolor the palette, accent, or window opacity when a bit style is chosen.
- Paste the training pictures into drawable. They are a fidelity reference only.
