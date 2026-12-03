"""Import the collapsed-terminal artwork and derive its dark_ae_ui variants.

Usage: python -I art/tools/gen_collapse_textures.py <repo_root> <artwork_dir>

<artwork_dir> holds the light files delivered by the artist:
  wireless_comprehensive_work_terminal_zoomout_gui.png  collapsed terminal background
  wcwt_extended_crafting.png                            adds the manual stonecutter background
  wcwt_states.png                                       adds the manual tab sprites and icons

wcwt_states.png is merged region by region, because the delivered sheet predates sprites added since.
Regions taken from it (256x256):
  (32,48)  80x16  manual tab icons 9x7 at x 32/48/64/80, providers-with-patterns icon 16x16 at x 96
  (64,192) 64x12  manual tab background 25x12: unselected at x 64, selected at x 97
  (160,32) 16x16  recoloured icon
Drawn here, in the style of the other extended UI button icons (14x14, content at 3..12):
  (112,48) collapse icon, (128,48) expand icon

The dark variants follow the colour roles of the existing dark_ae_ui textures.
"""
import os
import sys
from collections import deque

from PIL import Image

ROOT, SRC = sys.argv[1], sys.argv[2]
RES = os.path.join(ROOT, 'src', 'main', 'resources')
LIGHT = os.path.join(RES, 'assets', 'ae2', 'textures', 'guis', 'wcwt')
DARK = os.path.join(RES, 'resourcepacks', 'dark_ae_ui', 'assets', 'ae2', 'textures', 'guis', 'wcwt')
GUI = 'wireless_comprehensive_work_terminal_gui.png'
ZOOMOUT = 'wireless_comprehensive_work_terminal_zoomout_gui.png'
CRAFTING = 'wcwt_extended_crafting.png'
STATES = 'wcwt_states.png'

WHITE, FILL, SLOT, FRAME, EDGE, SHADE = (
    (242, 242, 242), (154, 159, 180), (173, 176, 196), (105, 109, 136), (65, 63, 84), (135, 143, 165))
ICON_SHADOW = (77, 77, 103)
D_WHITE, D_FILL, D_TOP, D_FRAME = (142, 142, 142), (45, 47, 60), (36, 38, 49), (20, 21, 29)
STATE_REGIONS = [(32, 48, 80, 16), (64, 192, 64, 12), (160, 32, 16, 16)]
STONECUTTER = (0, 118, 88, 61)
TAB_UNSELECTED, TAB_SELECTED = (64, 192, 25, 12), (97, 192, 25, 12)
SHIFT = 44

COLLAPSE = [
    '..AAAAAA..',
    '...AAAA...',
    '....AA....',
    'AAAA..AAAA',
    '..........',
    '....AA....',
    '...AAAA...',
    '..AAAAAA..',
]
EXPAND = [
    '....AA....',
    '...AAAA...',
    '..AAAAAA..',
    '..........',
    'AAAAAAAAAA',
    '..........',
    '..AAAAAA..',
    '...AAAA...',
    '....AA....',
]
DRIVE = [
    'AAAAAAAAAA',
    'A........A',
    'A.AA..AA.A',
    'A........A',
    'A.AA..AA.A',
    'A........A',
    'A.AA..AA.A',
    'A........A',
    'AAAAAAAAAA',
]


def load(directory, name):
    return Image.open(os.path.join(directory, name)).convert('RGBA')


def save(image, directory, name):
    image.save(os.path.join(directory, name))


def draw_icon(image, origin, rows):
    """White glyph with the 1px drop shadow the other extended UI icons have."""
    px = image.load()
    for y in range(16):
        for x in range(16):
            px[origin[0] + x, origin[1] + y] = (0, 0, 0, 0)
    cells = {(x, y) for y, row in enumerate(rows) for x, c in enumerate(row) if c == 'A'}
    for x, y in cells:
        px[origin[0] + 3 + x, origin[1] + 3 + y] = WHITE + (255,)
    for x, y in cells:
        if (x, y + 1) not in cells:
            px[origin[0] + 3 + x, origin[1] + 4 + y] = ICON_SHADOW + (255,)


def dark_stonecutter(light, dark):
    x0, y0, w, h = STONECUTTER
    src, dst = light.load(), dark.load()
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            colour = src[x, y][:3]
            if colour == WHITE:
                out = D_WHITE
            elif colour == FRAME:
                out = D_FRAME
            elif colour == FILL and y > y0 and y + 1 < y0 + h and src[x, y - 1][:3] in (FRAME, WHITE) \
                    and src[x, y + 1][:3] == SLOT:
                out = D_TOP  # first row inside a slot or list frame
            else:
                out = D_FILL
            dst[x, y] = out + (255,)


def dark_tabs(light, dark):
    src, dst = light.load(), dark.load()
    roles = {
        TAB_UNSELECTED: {WHITE: D_WHITE, EDGE: (18, 18, 22), SLOT: (49, 51, 62), SHADE: (34, 37, 45)},
        TAB_SELECTED: {WHITE: D_WHITE, EDGE: (18, 18, 22), FILL: D_FILL},
    }
    for (x0, y0, w, h), mapping in roles.items():
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                r, g, b, a = src[x, y]
                dst[x, y] = mapping.get((r, g, b), (41, 42, 52)) + (a,)


def dark_zoomout(zoom, light_gui, dark_gui):
    """Every pixel the collapsed background shares with the full one, in place or 44px up, keeps that dark colour."""
    w, h = zoom.size
    src, lg, dg = zoom.load(), light_gui.load(), dark_gui.load()
    out = Image.new('RGBA', zoom.size, (0, 0, 0, 0))
    dst = out.load()
    pending = []
    for y in range(h):
        for x in range(w):
            pixel = src[x, y]
            if pixel[3] == 0:
                continue
            if lg[x, y] == pixel:
                dst[x, y] = dg[x, y]
            elif y + SHIFT < h and lg[x, y + SHIFT] == pixel:
                dst[x, y] = dg[x, y + SHIFT]
            else:
                pending.append((x, y))
    # Redrawn pixels take the dark colour of the nearest resolved pixel that had the same light colour.
    unresolved = set(pending)
    for x, y in pending:
        seen, queue = {(x, y)}, deque([(x, y)])
        while queue:
            cx, cy = queue.popleft()
            if (cx, cy) not in unresolved and src[cx, cy] == src[x, y]:
                dst[x, y] = dst[cx, cy]
                break
            for nx, ny in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                if 0 <= nx < w and 0 <= ny < h and (nx, ny) not in seen and src[nx, ny][3]:
                    seen.add((nx, ny))
                    queue.append((nx, ny))
    return out, len(pending)


def main():
    zoom = load(SRC, ZOOMOUT)
    save(zoom, LIGHT, ZOOMOUT)
    dark_zoom, redrawn = dark_zoomout(zoom, load(LIGHT, GUI), load(DARK, GUI))
    save(dark_zoom, DARK, ZOOMOUT)

    crafting = load(SRC, CRAFTING)
    save(crafting, LIGHT, CRAFTING)
    dark_crafting = load(DARK, CRAFTING)
    dark_stonecutter(crafting, dark_crafting)
    save(dark_crafting, DARK, CRAFTING)

    delivered = load(SRC, STATES)
    states, dark_states = load(LIGHT, STATES), load(DARK, STATES)
    for x, y, w, h in STATE_REGIONS:
        region = delivered.crop((x, y, x + w, y + h))
        states.paste(region, (x, y))
        if (x, y) != (160, 32):
            dark_states.paste(region, (x, y))
    dark_tabs(delivered, dark_states)
    for sheet in (states, dark_states):
        draw_icon(sheet, (112, 48), COLLAPSE)
        draw_icon(sheet, (128, 48), EXPAND)
    save(states, LIGHT, STATES)
    save(dark_states, DARK, STATES)
    print('zoomout pixels recoloured by neighbour:', redrawn)


if __name__ == '__main__':
    main()
