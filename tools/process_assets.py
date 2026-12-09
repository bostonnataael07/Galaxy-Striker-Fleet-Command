#!/usr/bin/env python3
"""
Galaxy Striker - pipeline aset (dijalankan SEKALI oleh pengembang, hasilnya sudah ikut di src/resources).
Sumber asli TIDAK diubah: dibaca dari asset_source/. Hasil ditulis ke src/resources/images/<kategori>/.
Butuh: Python 3, Pillow, numpy, scipy.
"""
import glob, os, sys, json
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'asset_source')
OUT = os.path.join(ROOT, 'src', 'resources', 'images')
FILES = sorted(glob.glob(os.path.join(SRC, '*.png')))   # urutan alfabet nama file = nomor #0..#27 pada laporan
MANIFEST = []

def img(i): return Image.open(FILES[i]).convert('RGBA')

def save(im, cat, name, src, note=''):
    d = os.path.join(OUT, cat); os.makedirs(d, exist_ok=True)
    im.save(os.path.join(d, name + '.png'), optimize=True)
    MANIFEST.append((cat, name + '.png', src, im.width, im.height, note))

def atlas_boxes(i):
    a = np.array(img(i))[:, :, 3] > 20
    lab, _ = ndi.label(ndi.binary_dilation(a, iterations=4))
    out = []
    for s in ndi.find_objects(lab):
        y0, y1, x0, x1 = s[0].start, s[0].stop, s[1].start, s[1].stop
        if (x1 - x0) * (y1 - y0) >= 150: out.append((x0, y0, x1, y1))
    out.sort(key=lambda b: (b[1] // 40, b[0]))
    return out

BOX = {i: atlas_boxes(i) for i in (0, 6, 9)}

def main_part(c, it=3):
    """Simpan hanya komponen terbesar (membuang sisa sprite tetangga yang ikut terpotong)."""
    a = np.array(c)
    lab, n = ndi.label(ndi.binary_dilation(a[:, :, 3] > 20, iterations=it))
    if n > 1:
        sizes = ndi.sum(np.ones_like(lab), lab, range(1, n + 1))
        keep = lab == (1 + int(np.argmax(sizes)))
        a[:, :, 3] = np.where(keep, a[:, :, 3], 0)
    c = Image.fromarray(a)
    bb = c.getbbox()
    return c.crop(bb) if bb else c

def cut(atlas, idx, cat, name, pad=2, keep_all=False, box=None):
    im = img(atlas); x0, y0, x1, y1 = box or BOX[atlas][idx]
    c = im.crop((max(0, x0 - pad), max(0, y0 - pad), x1 + pad, y1 + pad))
    c = c if keep_all else main_part(c)
    bb = c.getbbox()
    if bb: c = c.crop(bb)
    save(c, cat, name, f'#{atlas}[{idx}]')

def grid(atlas, idx, cols, rows, cat, names):
    im = img(atlas); x0, y0, x1, y1 = BOX[atlas][idx]
    w, h = (x1 - x0) / cols, (y1 - y0) / rows
    k = 0
    for r in range(rows):
        for c in range(cols):
            cell = im.crop((int(x0 + c * w), int(y0 + r * h), int(x0 + (c + 1) * w), int(y0 + (r + 1) * h)))
            cell = main_part(cell, it=1)
            save(cell, cat, names[k], f'#{atlas}[{idx}] grid r{r}c{c}'); k += 1

def remove_bg(i, tol=28, light=False, ref=None, feather=0.8):
    """Buang latar yang menyentuh tepi (flood-fill dari border). Objek berwarna sama di dalam siluet aman."""
    im = img(i); a = np.array(im).astype(int)
    rgb = a[:, :, :3]
    if light:   # latar putih / abu terang / kotak-kotak terang
        cand = (rgb.min(axis=2) > 205) & ((rgb.max(axis=2) - rgb.min(axis=2)) < 22)
    else:
        r = np.array(ref if ref is not None else rgb[2, 2])
        cand = np.abs(rgb - r).sum(axis=2) < tol
    lab, _ = ndi.label(cand)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    bg = np.isin(lab, list(edge))
    bg = ndi.binary_dilation(bg, iterations=1) & cand | bg
    fg = ~bg
    fg = ndi.binary_opening(fg, iterations=1)
    lab2, n = ndi.label(fg)                     # buang bintik kecil, simpan komponen terbesar
    if n > 1:
        sizes = ndi.sum(fg, lab2, range(1, n + 1)); fg = lab2 == (1 + int(np.argmax(sizes)))
    fg = ndi.binary_fill_holes(fg) if i in HOLE_FILL else fg
    alpha = ndi.gaussian_filter(fg.astype(float), feather)
    alpha = np.clip((alpha - 0.35) / 0.55, 0, 1)
    out = np.array(im); out[:, :, 3] = (alpha * 255).astype(np.uint8)
    res = Image.fromarray(out)
    bb = res.getchannel('A').point(lambda v: 255 if v > 10 else 0).getbbox()
    return res.crop(bb)

HOLE_FILL = set()

def glow_key(i, thr=40, gain=1.0, crop=None):
    """Latar gelap permanen -> alpha berdasarkan kecerahan (cocok untuk efek cahaya/perisai)."""
    im = img(i).convert('RGB')
    if crop: im = im.crop(crop)
    a = np.array(im).astype(float)
    m = a.max(axis=2)
    alpha = np.clip((m - thr) / (255 - thr) * gain, 0, 1)
    rgb = np.where(alpha[..., None] > 0.01, np.clip((a - thr * (1 - alpha[..., None])) / np.maximum(alpha[..., None], 0.05), 0, 255), 0)
    out = np.dstack([rgb, alpha * 255]).astype(np.uint8)
    return Image.fromarray(out, 'RGBA')

def to_bg(i, cat, name, maxw=1920, q=88):
    im = Image.open(FILES[i]).convert('RGB')
    if im.width > maxw: im = im.resize((maxw, round(im.height * maxw / im.width)), Image.LANCZOS)
    d = os.path.join(OUT, cat); os.makedirs(d, exist_ok=True)
    im.save(os.path.join(d, name + '.jpg'), quality=q, optimize=True)
    MANIFEST.append((cat, name + '.jpg', f'#{i}', im.width, im.height, 'resize+jpeg'))

def main():
    # ---------------- PLAYER ----------------
    cut(9, 0, 'player', 'player_ship', box=(12, 34, 252, 275))
    HOLE_FILL.update({17, 27})
    save(remove_bg(17, tol=30), 'player', 'alt_white_blue', '#17', 'latar dihapus otomatis; kandidat skin/hangar')
    save(remove_bg(27, light=True), 'player', 'alt_silver_cyan', '#27', 'latar dihapus otomatis; kandidat tier Ultimate')

    # ---------------- ENEMIES ----------------
    cut(6, 15, 'enemies', 'scout_fighter')
    cut(6, 17, 'enemies', 'interceptor')
    cut(9, 2,  'enemies', 'heavy_cruiser')
    cut(9, 4,  'enemies', 'bomber')
    cut(9, 3,  'enemies', 'phantom')
    cut(6, 18, 'enemies', 'elite_guardian')

    # ---------------- BOSSES ----------------
    cut(9, 1, 'bosses', 'the_destroyer')
    cut(6, 19, 'bosses', 'galactic_overlord')       # keputusan pengguna: versi ungu pixel-art (konsisten dengan atlas)
    save(remove_bg(18, light=True), 'bosses', 'galactic_overlord_alt_crab', '#18', 'alternatif (disimpan, tidak dipakai default)')

    # ---------------- FLEET ----------------
    save(remove_bg(15, light=True), 'fleet', 'fighter_wingman', '#15', 'latar dihapus otomatis')
    HOLE_FILL.add(8)
    save(remove_bg(8, light=True), 'fleet', 'guardian_ship', '#8', 'latar dihapus otomatis')
    save(remove_bg(11, light=True), 'fleet', 'bomber_support', '#11', 'kotak-kotak palsu dihapus otomatis')
    cut(6, 2, 'fleet', 'clone_ship')
    cut(6, 3, 'fleet', 'squadron_member')
    cut(0, 91, 'fleet', 'squadron_support', keep_all=True)

    # ---------------- WEAPONS ----------------
    for n, (a, k) in {'laser_blue_1': (9, 7), 'laser_blue_2': (9, 8), 'laser_blue_3': (9, 24),
                      'laser_long': (9, 5), 'plasma_bolt': (9, 9), 'laser_split': (9, 6),
                      'enemy_red_1': (9, 10), 'enemy_red_2': (9, 11), 'enemy_red_3': (9, 12),
                      'enemy_purple_1': (9, 13), 'enemy_purple_2': (9, 14), 'enemy_purple_3': (9, 15),
                      'enemy_orb_blue': (9, 16), 'enemy_orb_red': (9, 19)}.items():
        cut(a, k, 'weapons', n, keep_all=True)

    # ---------------- EFFECTS ----------------
    for n, k in enumerate([39, 40, 42, 43, 44, 45], 1): cut(9, k, 'effects', f'explosion_{n:02d}')
    cut(9, 46, 'effects', 'flash_star'); cut(9, 47, 'effects', 'fireball'); cut(9, 48, 'effects', 'energy_burst')
    for n, k in enumerate([51, 52, 55, 56, 57], 1): cut(9, k, 'effects', f'asteroid_{n}')
    save(glow_key(1, thr=48), 'effects', 'shield_sphere', '#1', 'alpha dari kecerahan; blend normal')
    save(glow_key(16, thr=50), 'effects', 'shield_dome', '#16', 'alpha dari kecerahan; blend normal')
    save(glow_key(12, thr=60), 'effects', 'boss_blast_sheet', '#12', 'sprite sheet 4x4 (16 frame)')
    save(glow_key(24, thr=36), 'effects', 'cyan_blast_sheet', '#24', 'sprite sheet 5x4 (20 frame), area tidak seragam')

    # ---------------- ITEMS ----------------
    grid(9, 49, 5, 2, 'items', ['pu_shield', 'pu_heart', 'pu_star', 'pu_upgrade', 'pu_energy',
                                'pu_shield2', 'pu_crystal', 'pu_coin', 'pu_magnet', 'pu_nuke'])
    # ikon resource (#2): grid 10 kolom x 5 baris; ikon senjata (#4): grid 6 x 3 (ubin 256 px)
    im2 = Image.open(FILES[2]).convert('RGBA')
    rows2 = [(35, 104), (126, 195), (216, 285), (308, 376), (400, 467)]
    for r, (y0, y1) in enumerate(rows2):
        for c in range(10):
            x0 = round(30 + c * 69.5)
            save(im2.crop((x0, y0 - 1, x0 + 68, y1 + 1)), 'items', f'icon_r{r + 1}c{c + 1:02d}', '#2', 'ikon grid 10x5')
    im4 = Image.open(FILES[4]).convert('RGBA')
    xs = [70, 376, 682, 988, 1294, 1600]; ys = [60, 366, 672]
    for r, y in enumerate(ys):
        for c, x in enumerate(xs):
            save(im4.crop((x, y, x + 256, y + 256)).resize((128, 128), Image.LANCZOS), 'weapons', f'icon_r{r + 1}c{c + 1}', '#4', 'ikon grid 6x3')
    # ---------------- UI ----------------
    cut(9, 59, 'ui', 'hud_panel', keep_all=True); cut(9, 62, 'ui', 'banner_game_over', keep_all=True); cut(9, 63, 'ui', 'panel_paused', keep_all=True)
    cut(9, 64, 'ui', 'banner_stage_clear', keep_all=True); cut(9, 65, 'ui', 'btn_pause', keep_all=True); cut(9, 60, 'ui', 'menu_buttons_baked', keep_all=True)
    cut(9, 61, 'ui', 'btn_easy_hard', keep_all=True); cut(6, 56, 'ui', 'banner_victory', keep_all=True, box=(1276, 842, 1526, 920)); cut(6, 48, 'ui', 'hearts', keep_all=True)
    cut(6, 49, 'ui', 'shield_bar', keep_all=True); cut(6, 57, 'ui', 'energy_bar_a', keep_all=True); cut(6, 58, 'ui', 'energy_bar_b', keep_all=True)
    cut(6, 94, 'ui', 'icon_buttons', keep_all=True); cut(0, 88, 'ui', 'hp_shield_bars', keep_all=True); cut(0, 90, 'ui', 'score_level_bars', keep_all=True)
    cut(9, 53, 'backgrounds', 'deco_earth'); cut(9, 54, 'backgrounds', 'deco_station'); cut(6, 66, 'backgrounds', 'deco_planet_blue')

    # ---------------- BACKGROUNDS (JPEG, max 1920px lebar) ----------------
    for i, n in {22: 'menu_alien_planet', 21: 'victory_ringed_planet', 19: 'wave_01_03_blue_field',
                 14: 'wave_04_06_nebula', 25: 'wave_07_09_cloud', 23: 'wave_10_burning_asteroid',
                 20: 'wave_11_12_green_asteroids', 13: 'wave_13_14_wreck', 3: 'wave_15_purple_nebula'}.items():
        to_bg(i, 'backgrounds', n)

    with open(os.path.join(ROOT, 'docs', 'asset_manifest.csv'), 'w', encoding='utf-8') as f:
        f.write('kategori,file,sumber,lebar,tinggi,catatan\n')
        for r in MANIFEST: f.write(','.join(str(x) for x in r) + '\n')
    print(len(MANIFEST), 'file dihasilkan')

if __name__ == '__main__':
    main()
