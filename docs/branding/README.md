# Branding

A glowing chat bubble made of blocks. It belongs to Minecraft at first sight, and the colors show that this one is new.

| File | For |
|---|---|
| `logo.svg`, `logo.png` (512 px) | Icon of the mod, the plugin and the repository |
| `mark.svg`, `mark.png` (1024 px) | The bubble alone with a transparent background |
| `banner.png` (1792 px, below 1 MB) | Top of the README. The windows in it are cut out of `docs/images/windows.webp`. |

| Color | Value | Use |
|---|---|---|
| Glow | `#FFCC1A` → `#FF730D` → `#FF1F73` → `#8C26FF` | The bubble and one word at most |
| Night | `#0B0811`, `#170D22`, `#3A1640` | Backgrounds of pictures |
| Accent in the game | `#FFAA00` on `#141519` | What is active or important |

The game stays calmer than the pictures: one accent color, no gradients. Servers can replace it, but not the branding of the
project.

The wording is simple and friendly: say what something does for the player, no exclamation marks, no superlatives.

The bubble is drawn by `logo.py`, the banner is `banner.html`. After a change create the pictures again:

```bash
scripts/branding.sh
```

The logo was made by AI. Some platforms do not accept that, see [releasing](../releasing.md#where-to-publish).
