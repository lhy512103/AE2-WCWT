"""Generate the drive sidebar / cell workbench drawer backgrounds (light + dark_ae_ui) and the drive card.

Usage: python -I art/tools/gen_drive_textures.py <repo_root> [ae2_ref_dir preview_png]

The frame, face, slot bevel and scrollbar track come from wcwt_curios.png (toolkit / curios sidebar).
Every slot group has a complete 1px highlight outline, like the curios grid; the content areas
(drive list, config grid) use the darker pattern-management fill for depth.
Widgets AE2 already ships are rendered natively in code, not baked:
  search box -> AETextField, scrollbar handle -> Scrollbar.SMALL,
  drawer buttons -> Icon.TOOLBAR_BUTTON_BACKGROUND + AE2 setting icons (scaled to 12x12),
  priority button -> Icon.TAB_BUTTON_BACKGROUND + Icon.PRIORITY scaled to 10x10 (like the return button),
  empty slot ghosts -> Icon.BACKGROUND_STORAGE_CELL / Icon.BACKGROUND_UPGRADE.

wcwt_drive_panel.png (256x256):
  (0,0)    134x186  background. title (4,3); search box x44 y2 w64 h12; return button (111,-8)
                    list outline x3..115 y15..176, interior (4,16) 111x160 = 3 drive cards
                    scrollbar track x119..123 y15..176 (widget left 118 top 15 height 160)
  (136,0)  111x53   drive card, stride 53: header 12px (name x3 y2, coords after the name),
                    priority button (99,1) 10x10, cell items (3+18i, 15+18j) 5x2,
                    bytes bar interior (97,16) 3x32, types bar interior (104,16) 3x32, divider row 52
  (160,56) 3x32     bar fill bytes (green), (164,56) types (blue); draw the bottom part only

wcwt_cell_drawer.png (256x256):
  (0,0)    134x94   drawer background, slides up over the bottom of the drive panel
                    title (4,4); AE2 buttons 12x12 at x66/79/92/105 y2 (bottom y13)
                    cell placeholder item (4,17) (display only, the cell stays in its drive)
                    upgrade items (25+18i,17) i<4
                    battery gauge: frame baked at (102,19) 25x12, fill interior (104,21) 19x8
                    config items (4+18i, 37+18j) 6x3; scrollbar widget left 118 top 36 height 54
  (0,100)  19x8     battery fill green, (0,110) orange, (0,120) red; draw the left part only
"""
import base64
import glob
import io
import json
import os
import re
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = sys.argv[1]
REF = sys.argv[2] if len(sys.argv) > 2 else None
PREVIEW = sys.argv[3] if len(sys.argv) > 3 else None
RES = os.path.join(ROOT, 'src', 'main', 'resources')
DIRS = {
    'light': os.path.join(RES, 'assets', 'ae2', 'textures', 'guis', 'wcwt'),
    'dark': os.path.join(RES, 'resourcepacks', 'dark_ae_ui', 'assets', 'ae2', 'textures', 'guis', 'wcwt'),
}
ITEM_DIR = os.path.join(RES, 'assets', 'wcwt', 'textures', 'item')
PANEL_W, PANEL_H = 134, 186
DRAWER_H = 94
TRACK_X0, TRACK_X1, TRACK_Y0, TRACK_Y1 = 119, 123, 15, 176
CARD_UV = (136, 0)
CARD_W, CARD_H = 111, 53
BAR_UV = (160, 56)
BAR_H = 32
CELL_ROW_Y = 16      # outline of the cell / upgrade group
CFG_Y = 36           # outline of the config group
BAT_X, BAT_Y = 102, 19
BAT_FILL_W, BAT_FILL_H = 19, 8
BAT_FILL_UV = (0, 100)

THEMES = {
    'light': dict(hi='f2f2f2', face='cbccd4', slot='adb0c4', slot_top='9a9fb4', cslot_top='c1c3ce',
                  deep='878fa5', header='9a9fb4', header_hi='adb0c4', divider='696d88', bar_in='696d88',
                  bat_edge='413f54'),
    'dark': dict(hi='8e8e8e', face='42434b', slot='2d2f3c', slot_top='242631', cslot_top='242631',
                 deep='1d2029', header='2d2f3c', header_hi='42434b', divider='14151d', bar_in='14151d',
                 bat_edge='8e8e8e'),
}
TEXT = {
    'light': dict(title=(0x40, 0x40, 0x40, 255), name=(0x30, 0x30, 0x38, 255), coord=(0x1f, 0x4e, 0x8c, 255)),
    'dark': dict(title=(0xd8, 0xd8, 0xd8, 255), name=(0xe0, 0xe0, 0xe6, 255), coord=(0x8f, 0xb4, 0xec, 255)),
}
BAR_COLORS = ('5ccf6a', '4aa3ef')
BAT_COLORS = ('5ccf6a', 'f0a43a', 'e05252')


def hx(s, a=255):
    s = s.lstrip('#')
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def blank():
    return Image.new('RGBA', (256, 256), (0, 0, 0, 0))


class Painter:
    def __init__(self, im, theme):
        self.d = ImageDraw.Draw(im)
        self.t = THEMES[theme]

    def c(self, k):
        if isinstance(k, tuple):
            return k
        return hx(self.t.get(k, k))

    def rect(self, x, y, w, h, k):
        self.d.rectangle([x, y, x + w - 1, y + h - 1], fill=self.c(k))

    def outline(self, x0, y0, x1, y1, k='hi'):
        self.d.rectangle([x0, y0, x1, y1], outline=self.c(k))

    def slots(self, x, y, cols, rows, top):
        for j in range(rows):
            for i in range(cols):
                self.rect(x + 18 * i, y + 18 * j, 16, 16, 'slot')
                self.rect(x + 18 * i, y + 18 * j, 16, 1, top)

    def group(self, x0, y0, cols, rows, bg, top):
        """Slot group with a complete highlight outline at (x0,y0); first slot at (x0+1,y0+1)."""
        w, h = cols * 18 - 2, rows * 18 - 2
        self.rect(x0 + 1, y0 + 1, w, h, bg)
        self.outline(x0, y0, x0 + w + 1, y0 + h + 1)
        self.slots(x0 + 1, y0 + 1, cols, rows, top)


def curios(theme):
    return Image.open(os.path.join(DIRS[theme], 'wcwt_curios.png')).convert('RGBA')


def build_panel(theme, src):
    im = blank()
    im.paste(src.crop((0, 0, PANEL_W, PANEL_H)), (0, 0))
    p = Painter(im, theme)
    p.rect(0, 2, TRACK_X0, 180, 'face')
    p.rect(4, 16, 111, 160, 'deep')
    p.outline(3, 15, 115, 176)

    cx, cy = CARD_UV
    p.rect(cx, cy, CARD_W, CARD_H, 'deep')
    p.rect(cx, cy, CARD_W, 12, 'header')
    p.rect(cx, cy, CARD_W, 1, 'header_hi')
    p.rect(cx, cy + 11, CARD_W, 1, 'divider')
    p.slots(cx + 3, cy + 15, 5, 2, 'slot_top')
    for bx in (96, 103):
        p.outline(cx + bx, cy + 15, cx + bx + 4, cy + 48)
        p.rect(cx + bx + 1, cy + 16, 3, BAR_H, 'bar_in')
    p.rect(cx, cy + 52, CARD_W, 1, 'divider')

    for k, col in enumerate(BAR_COLORS):
        base = hx(col)
        light = tuple(min(255, v + 45) for v in base[:3]) + (255,)
        x = BAR_UV[0] + 4 * k
        p.rect(x, BAR_UV[1], 3, BAR_H, base)
        p.rect(x, BAR_UV[1], 1, BAR_H, light)
    return im


def build_drawer(theme, src):
    im = blank()
    im.paste(src.crop((0, 0, PANEL_W, 2)), (0, 0))
    mid = src.crop((0, 8, PANEL_W, 9))
    for y in range(2, DRAWER_H - 4):
        im.paste(mid, (0, y))
    im.paste(src.crop((0, PANEL_H - 4, PANEL_W, PANEL_H)), (0, DRAWER_H - 4))
    p = Painter(im, theme)
    p.group(3, CELL_ROW_Y, 1, 1, 'face', 'cslot_top')
    p.group(24, CELL_ROW_Y, 4, 1, 'face', 'cslot_top')

    # battery gauge: 23x12 body + 2x6 terminal nub
    p.rect(BAT_X + 1, BAT_Y + 1, 21, 10, 'bar_in')
    p.outline(BAT_X, BAT_Y, BAT_X + 22, BAT_Y + 11, 'bat_edge')
    p.rect(BAT_X + 23, BAT_Y + 3, 2, 6, 'bat_edge')
    p.rect(BAT_X + 1, BAT_Y + 1, 21, 1, 'divider')

    p.group(3, CFG_Y, 6, 3, 'deep', 'slot_top')
    half = 27
    im.paste(src.crop((TRACK_X0, TRACK_Y0, TRACK_X1 + 1, TRACK_Y0 + half)), (TRACK_X0, CFG_Y))
    im.paste(src.crop((TRACK_X0, TRACK_Y1 + 1 - half, TRACK_X1 + 1, TRACK_Y1 + 1)), (TRACK_X0, CFG_Y + half))

    for k, col in enumerate(BAT_COLORS):
        base = hx(col)
        light = tuple(min(255, v + 45) for v in base[:3]) + (255,)
        x, y = BAT_FILL_UV[0], BAT_FILL_UV[1] + 10 * k
        p.rect(x, y, BAT_FILL_W, BAT_FILL_H, base)
        p.rect(x, y, BAT_FILL_W, 1, light)
        # segment gaps every 5px make it read as a battery, not a progress bar
        for gx in (4, 9, 14):
            p.rect(x + gx, y, 1, BAT_FILL_H, tuple(max(0, v - 50) for v in base[:3]) + (255,))
    return im


def build_card():
    """Same blank card as the other WCWT cards, with a monochrome three-bay drive front."""
    im = Image.open(os.path.join(ITEM_DIR, 'toolkit_card.png')).convert('RGBA')
    px = im.load()
    bg = px[3, 2]
    for y in range(3, 10):
        for x in range(3, 11):
            px[x, y] = bg
    pal = {'6': (0x61, 0x66, 0x6d, 255), '7': (0x79, 0x7e, 0x84, 255), 'c': (0xc1, 0xc3, 0xc7, 255)}
    rows = ['666666', '6ccc76', '666666', '6ccc76', '666666', '6ccc76', '666666']
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            px[3 + i, 3 + j] = pal[ch]
    return im


def data_url(im):
    buf = io.BytesIO()
    im.save(buf, format='PNG')
    return 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()


# ---------------------------------------------------------------- preview only

def load_ref(name):
    p = os.path.join(REF, name)
    return Image.open(p).convert('RGBA') if os.path.exists(p) else None


def parse_icons():
    p = os.path.join(REF, 'Icon.java')
    icons = {}
    if not os.path.exists(p):
        return icons
    pat = re.compile(r'^\s*([A-Z][A-Z0-9_]*)\(\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*(\d+)\s*,\s*(\d+))?')
    with open(p, encoding='utf-8') as f:
        for line in f:
            m = pat.match(line)
            if m:
                x, y = int(m.group(2)), int(m.group(3))
                w = int(m.group(4)) if m.group(4) else 16
                h = int(m.group(5)) if m.group(5) else 16
                icons[m.group(1)] = (x, y, w, h)
    return icons


def icon(ref, name, size=None, alpha=None):
    icons, st = ref['icons'], ref['states']
    if not st or name not in icons:
        return None
    x, y, w, h = icons[name]
    g = st.crop((x, y, x + w, y + h))
    if size:
        g = g.resize(size, Image.BOX)
    if alpha is not None:
        g.putalpha(g.getchannel('A').point(lambda v: v * alpha // 100))
    return g


def paste(dst, im, pos):
    if im is not None:
        dst.alpha_composite(im, pos)


def scene(theme, panel, drawer, ref, open_):
    tc = TEXT[theme]
    s = panel.crop((0, 0, PANEL_W, PANEL_H)).copy()
    d = ImageDraw.Draw(s)
    font = ImageFont.load_default(size=8)
    d.text((4, 3), 'Drives', fill=tc['title'], font=font)
    tf = ref['text_field']
    if tf:
        s.alpha_composite(tf.crop((0, 0, 1, 12)), (44, 2))
        s.alpha_composite(tf.crop((1, 0, 63, 12)), (45, 2))
        s.alpha_composite(tf.crop((127, 0, 128, 12)), (107, 2))
    cells = ref['cells']
    card = panel.crop((CARD_UV[0], CARD_UV[1], CARD_UV[0] + CARD_W, CARD_UV[1] + CARD_H))
    tab = icon(ref, 'TAB_BUTTON_BACKGROUND', size=(10, 10))
    tab_focus = icon(ref, 'TAB_BUTTON_BACKGROUND_FOCUS', size=(11, 11))
    prio = icon(ref, 'PRIORITY', size=(8, 8))
    cell_ghost = icon(ref, 'BACKGROUND_STORAGE_CELL', alpha=55)
    up_ghost = icon(ref, 'BACKGROUND_UPGRADE', alpha=55)
    states = ref['wcwt_states_' + theme]
    editing = (0, 1)
    for k, (filled, fb, ft) in enumerate(((7, 0.62, 0.35), (10, 0.88, 0.7), (4, 0.2, 0.1))):
        x, y = 4, 16 + 53 * k
        s.alpha_composite(card, (x, y))
        name = 'ME Drive'
        d.text((x + 3, y + 2), name, fill=tc['name'], font=font)
        nx = x + 3 + int(d.textlength(name, font=font)) + 4
        d.text((nx, y + 2), '%d, 64, %d' % (120 + 3 * k, -40 + k), fill=tc['coord'], font=font)
        paste(s, tab_focus if k == 1 else tab, (x + 99, y + 1))
        paste(s, prio, (x + 100, y + 1))
        for n in range(10):
            ix, iy = x + 3 + 18 * (n % 5), y + 15 + 18 * (n // 5)
            if n < filled and cells:
                s.alpha_composite(cells[n % len(cells)], (ix, iy))
            else:
                paste(s, cell_ghost, (ix, iy))
        for bx, frac, u in ((97, fb, BAR_UV[0]), (104, ft, BAR_UV[0] + 4)):
            h = max(1, round(BAR_H * frac))
            s.alpha_composite(panel.crop((u, BAR_UV[1] + BAR_H - h, u + 3, BAR_UV[1] + BAR_H)),
                              (x + bx, y + 16 + BAR_H - h))
        if (k, 1) == editing and states:
            s.alpha_composite(states.crop((32, 128, 50, 146)), (x + 3 + 18 - 1, y + 15 - 1))
    sc = ref['small_scroller']
    paste(s, sc, (118, 15))
    if open_:
        dy = PANEL_H - DRAWER_H
        s.alpha_composite(drawer.crop((0, 0, PANEL_W, DRAWER_H)), (0, dy))
        d.text((4, dy + 4), 'Cell Workbench', fill=tc['title'], font=font)
        bg = icon(ref, 'TOOLBAR_BUTTON_BACKGROUND', size=(12, 12))
        for bx, name in zip((66, 79, 92, 105), ('COG', 'CLEAR', 'COPY_MODE_ON', 'FUZZY_PERCENT_25')):
            paste(s, bg, (bx, dy + 2))
            paste(s, icon(ref, name, size=(10, 10)), (bx + 1, dy + 3))
        if cells:
            s.alpha_composite(cells[1 % len(cells)], (4, dy + CELL_ROW_Y + 1))
        for i in range(4):
            paste(s, up_ghost, (25 + 18 * i, dy + CELL_ROW_Y + 1))
        fill = drawer.crop((BAT_FILL_UV[0], BAT_FILL_UV[1], BAT_FILL_UV[0] + round(BAT_FILL_W * 0.62),
                            BAT_FILL_UV[1] + BAT_FILL_H))
        s.alpha_composite(fill, (BAT_X + 2, dy + BAT_Y + 2))
        paste(s, sc, (118, dy + CFG_Y))
    return s


def preview(panels, drawers):
    def states_for(theme):
        p = os.path.join(DIRS[theme], 'wcwt_states.png')
        return Image.open(p).convert('RGBA') if os.path.exists(p) else None

    ref = {
        'text_field': load_ref('text_field.png'),
        'small_scroller': load_ref('small_scroller.png'),
        'states': load_ref('states.png'),
        'icons': parse_icons(),
        'cells': [Image.open(p).convert('RGBA') for p in sorted(glob.glob(os.path.join(REF, '*storage_cell*.png')))
                  if Image.open(p).size == (16, 16)][:6],
        'wcwt_states_light': states_for('light'),
        'wcwt_states_dark': states_for('dark'),
    }
    shots = [scene('light', panels['light'], drawers['light'], ref, False),
             scene('light', panels['light'], drawers['light'], ref, True),
             scene('dark', panels['dark'], drawers['dark'], ref, True)]
    out = Image.new('RGBA', (PANEL_W * 3 + 20, PANEL_H), (60, 60, 60, 255))
    for i, sh in enumerate(shots):
        out.alpha_composite(sh, ((PANEL_W + 10) * i, 0))
    return out.resize((out.width * 3, out.height * 3), Image.NEAREST)


def main():
    panels, drawers = {}, {}
    for theme in ('light', 'dark'):
        src = curios(theme)
        panels[theme] = build_panel(theme, src)
        drawers[theme] = build_drawer(theme, src)
        panels[theme].save(os.path.join(DIRS[theme], 'wcwt_drive_panel.png'), optimize=True)
        drawers[theme].save(os.path.join(DIRS[theme], 'wcwt_cell_drawer.png'), optimize=True)
    card = build_card()
    card.save(os.path.join(ITEM_DIR, 'drive_card.png'), optimize=True)

    bb_path = os.path.join(ROOT, 'art', 'drive_panel.bbmodel')
    with open(bb_path, encoding='utf-8') as f:
        bb = json.load(f)
    mapping = {
        'drive_panel_light.png': panels['light'], 'cell_drawer_light.png': drawers['light'],
        'drive_panel_dark.png': panels['dark'], 'cell_drawer_dark.png': drawers['dark'],
        'drive_card.png': card,
    }
    for tex in bb.get('textures', []):
        im = mapping.get(tex.get('name'))
        if im is None:
            continue
        tex['source'] = data_url(im)
        tex.pop('layers', None)
        tex['layers_enabled'] = False
    bb['name'] = 'WCWT Drive Sidebar + Cell Workbench Drawer'
    with open(bb_path, 'w', encoding='utf-8') as f:
        json.dump(bb, f, ensure_ascii=False, separators=(',', ':'))

    if REF and PREVIEW:
        preview(panels, drawers).save(PREVIEW)
    print('ok')


if __name__ == '__main__':
    main()
