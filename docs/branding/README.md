# Branding

Two chat windows, the front one is a speech bubble with tabs, and a dot for unread messages. It stays readable at 32 pixels.

| File | For |
|---|---|
| `logo.svg`, `logo.png` (512 px) | Icon of the mod, the plugin and the repository |
| `banner.svg`, `banner.png` (1280 px) | Top of the README |

| Color | Value | Use |
|---|---|---|
| Accent | `#FFAA00` | What is active or important |
| Background | `#141519` | Screens and the logo |
| Window | `#2B2E38` | Second level |
| Text | `#F1F2F6` | Everything to read |
| Quiet text | `#9498A8` | Explanations |

Mod and project use the same colors, so they look like one piece. Servers can replace them in the game.

The wording is simple and friendly: say what something does for the player, no exclamation marks, no superlatives.

After changing an SVG create the PNGs again:

```bash
cd docs/branding && rsvg-convert -w 512 logo.svg -o logo.png && rsvg-convert -w 1280 banner.svg -o banner.png
```

The logo was made by AI. Some platforms do not accept that, see [releasing](../releasing.md#where-to-publish).
