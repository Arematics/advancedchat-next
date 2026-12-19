"""Draws the chat bubble out of blocks: logo.svg with a background, mark.svg without. See scripts/branding.sh."""

from pathlib import Path

# o is a lit block
BUBBLE = [
    ".############.",
    "##############",
    "##############",
    "##oo##oo##oo##",
    "##oo##oo##oo##",
    "##############",
    "##############",
    ".############.",
    "..####........",
    "..###.........",
    "..#...........",
]
DEPTH = 3
WIDTH = len(BUBBLE[0])
HEIGHT = len(BUBBLE)
# From the top left to the bottom right
COLORS = [(255, 204, 26), (255, 115, 13), (255, 31, 115), (140, 38, 255)]
LIGHT = "#fff6e6"


def block(x, y):
    return BUBBLE[y][x] if 0 <= y < HEIGHT and 0 <= x < WIDTH else "."


def project(x, y, z):
    return x * .95 - z * .5, x * .2 + z * .3 + y * .98


def color(x, y, brightness):
    place = min(.999, x / WIDTH * .55 + y / HEIGHT * .6) * (len(COLORS) - 1)
    start, share = int(place), place % 1
    mixed = [a + (b - a) * share for a, b in zip(COLORS[start], COLORS[start + 1])]
    return "#%02x%02x%02x" % tuple(min(255, round(part * brightness)) for part in mixed)


def top_color(x):
    return "#%02x%02x%02x" % (255, round(237 - 89 * x / WIDTH), round(158 - 25 * x / WIDTH))


def face(corners, fill):
    points = " L".join("%.2f %.2f" % project(*corner) for corner in corners)
    return f'<path d="M{points}Z" fill="{fill}" stroke="{fill}" stroke-width=".03" stroke-linejoin="round"/>'


def bubble():
    faces = []
    # Blocks further right and up are behind the others
    for x in range(WIDTH):
        for y in reversed(range(HEIGHT)):
            if block(x, y) == ".":
                continue
            if block(x, y - 1) == ".":
                faces.append(face([(x, y, 0), (x + 1, y, 0), (x + 1, y, DEPTH), (x, y, DEPTH)], top_color(x)))
            if block(x + 1, y) == ".":
                side = [(x + 1, y, 0), (x + 1, y, DEPTH), (x + 1, y + 1, DEPTH), (x + 1, y + 1, 0)]
                faces.append(face(side, color(x, y, .42)))
            # Small differences make single blocks visible
            fill = LIGHT if block(x, y) == "o" else color(x, y, .9 + (x * 7 + y * 13) % 5 * .02)
            front = [(x, y, DEPTH), (x + 1, y, DEPTH), (x + 1, y + 1, DEPTH), (x, y + 1, DEPTH)]
            faces.append(face(front, fill))
    return "".join(faces)


def picture(size, background):
    corners = [
        project(x + a, y + b, z)
        for y in range(HEIGHT) for x in range(WIDTH) if block(x, y) != "."
        for a in (0, 1) for b in (0, 1) for z in (0, DEPTH)
    ]
    left, right = min(x for x, _ in corners), max(x for x, _ in corners)
    top, bottom = min(y for _, y in corners), max(y for _, y in corners)
    scale = size / max(right - left, bottom - top)
    move = f"{256 - (left + right) / 2 * scale:.1f} {256 - (top + bottom) / 2 * scale:.1f}"
    blocks = f'<g transform="translate({move}) scale({scale:.3f})">{bubble()}</g>'
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
<defs>
<radialGradient id="night" cx=".5" cy=".55" r=".75">
<stop offset="0" stop-color="#3a1640"/><stop offset=".55" stop-color="#170d22"/><stop offset="1" stop-color="#0b0811"/>
</radialGradient>
<filter id="glow" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="26"/></filter>
</defs>
{background}
<g filter="url(#glow)" opacity=".55">{blocks}</g>
{blocks}
</svg>
'''


folder = Path(__file__).parent
folder.joinpath("logo.svg").write_text(picture(424, '<rect width="512" height="512" rx="116" fill="url(#night)"/>'))
folder.joinpath("mark.svg").write_text(picture(372, ""))
