#!/usr/bin/env python3
"""
Menyintesis 8 tema musik Galaxy Striker (numpy) -> WAV PCM 16-bit mono 22.05 kHz di src/resources/sounds/music/.
Seluruh nada, pola drum, dan harmoni ditulis di skrip ini (komposisi ORISINAL, tanpa sampel/lisensi pihak ketiga).
Loop dibuat mulus: ekor reverb/delay dilipat kembali ke awal sehingga tidak ada klik di titik ulang.
    python3 tools/generate_music.py
"""
import os, wave
import numpy as np

SR = 22050
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'resources', 'sounds', 'music')
rng = np.random.default_rng(777)
Q = {'m': [0, 3, 7], 'M': [0, 4, 7], 'd': [0, 3, 6], 's': [0, 2, 7], 'm7': [0, 3, 7, 10], 'M7': [0, 4, 7, 11]}

def hz(m): return 440.0 * 2 ** ((m - 69) / 12.0)

def osc(f, n, kind='saw', det=0.0):
    t = np.arange(n) / SR
    f = f * (1 + det)
    K = max(1, min(14, int((SR / 2 - 200) / f)))
    x = np.zeros(n)
    for k in range(1, K + 1):
        if kind == 'saw': x += np.sin(2 * np.pi * f * k * t) / k
        elif kind == 'square' and k % 2: x += np.sin(2 * np.pi * f * k * t) / k
        elif kind == 'tri' and k % 2: x += ((-1) ** ((k - 1) // 2)) * np.sin(2 * np.pi * f * k * t) / (k * k)
        elif kind == 'sine' and k == 1: x += np.sin(2 * np.pi * f * t)
    return x

def adsr(n, a, d, s, r):
    e = np.ones(n) * s
    na, nd, nr = int(a * SR), int(d * SR), int(r * SR)
    na = min(na, n); e[:na] = np.linspace(0, 1, max(na, 1), endpoint=False)
    nd = min(nd, n - na)
    if nd > 0: e[na:na + nd] = np.linspace(1, s, nd)
    nr = min(nr, n)
    if nr > 0: e[n - nr:] *= np.linspace(1, 0, nr)
    return e

class Track:
    def __init__(self, bpm, bars):
        self.bpm, self.bars = bpm, bars
        self.step = 60.0 / bpm / 4                      # 16th note
        self.N = int(round(bars * 16 * self.step * SR))
        self.buf = {k: np.zeros(self.N) for k in ('pad', 'bass', 'arp', 'lead', 'drum')}
    def place(self, layer, x, step_pos):
        i = int(step_pos * self.step * SR); b = self.buf[layer]
        idx = (i + np.arange(len(x))) % self.N
        np.add.at(b, idx, x)
    def tone(self, layer, midi, start, length, kind='saw', gain=0.3, a=0.01, d=0.1, s=0.7, r=0.1, det=0.0, vib=0.0):
        n = int((length * self.step + r) * SR)
        x = osc(hz(midi), n, kind, det)
        if vib:
            x = x * (1 + vib * np.sin(2 * np.pi * 5.2 * np.arange(n) / SR))
        self.place(layer, x * adsr(n, a, d, s, r) * gain, start)
    def kick(self, start, gain=0.9):
        n = int(0.28 * SR); t = np.arange(n) / SR
        f = 45 + 110 * np.exp(-t * 28)
        x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 9) * gain
        self.place('drum', x, start)
    def snare(self, start, gain=0.5):
        n = int(0.2 * SR); t = np.arange(n) / SR
        x = (rng.standard_normal(n) * 0.8 + np.sin(2 * np.pi * 190 * t)) * np.exp(-t * 22) * gain
        self.place('drum', x, start)
    def hat(self, start, gain=0.18, open_=False):
        n = int((0.18 if open_ else 0.045) * SR); t = np.arange(n) / SR
        x = np.diff(rng.standard_normal(n + 1)) * np.exp(-t * (14 if open_ else 70)) * gain
        self.place('drum', x, start)
    def tom(self, start, midi=45, gain=0.6):
        n = int(0.35 * SR); t = np.arange(n) / SR
        f = hz(midi) * (1 + 0.8 * np.exp(-t * 18))
        x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 7) * gain
        self.place('drum', x, start)

def reverb(x, seconds, wet):
    n = int(seconds * SR); ir = rng.standard_normal(n) * np.exp(-np.arange(n) / SR * (6.0 / seconds))
    ir[:int(0.012 * SR)] *= np.linspace(0, 1, int(0.012 * SR))
    L = len(x) + n
    y = np.fft.irfft(np.fft.rfft(np.tile(x, 2), L * 2) * np.fft.rfft(ir, L * 2))[:len(x) * 2 + n]
    y = y[len(x):2 * len(x)]                           # bagian tengah = loop sudah "teredam" kedua sisi
    y /= (np.max(np.abs(y)) + 1e-9)
    return x * (1 - wet) + y * wet * np.max(np.abs(x))

def delay(x, ms, fb, wet):
    d = int(ms / 1000 * SR); y = x.copy(); g = wet
    for k in range(1, 5):
        y += np.roll(x, d * k) * g; g *= fb
    return y

def chord_notes(root, q, octv=0):
    return [root + i + 12 * octv for i in Q[q]]

def write_wav(name, x, peak=0.85, once=False):
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    if once:
        n = int(0.05 * SR); x[-n:] *= np.linspace(1, 0, n)
    os.makedirs(OUT, exist_ok=True)
    with wave.open(os.path.join(OUT, name + '.wav'), 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 32767).astype('<i2').tobytes())
    print(f'music/{name}.wav  {len(x)/SR:.1f}s  {"sekali" if once else "loop"}')

def lowpass_slow(x, cutoff):
    a = 1 - np.exp(-2 * np.pi * cutoff / SR); y = np.zeros_like(x); s = 0.0
    for i in range(len(x)):
        s += a * (x[i] - s); y[i] = s
    return y

def render(T, mix, rev=(2.2, 0.25), dly=None, once=False, name='x'):
    out = np.zeros(T.N)
    for k, g in mix.items(): out += T.buf[k] * g
    if dly: out = delay(out, *dly)
    if not once: out = reverb(out, *rev)
    write_wav(name, out, once=once)

def pad(T, prog, gain=0.22, oct_=-1, attack=0.5, kind='saw'):
    for bar, (root, q) in enumerate(prog * (T.bars // len(prog))):
        for m in chord_notes(root, q, oct_):
            T.tone('pad', m, bar * 16, 16, kind, gain, a=attack, d=0.5, s=0.8, r=0.9, det=0.004)
            T.tone('pad', m, bar * 16, 16, kind, gain * 0.7, a=attack, d=0.5, s=0.8, r=0.9, det=-0.005)

def arp(T, prog, pattern, gain=0.12, oct_=1, kind='tri', length=2, decay=0.25):
    for bar, (root, q) in enumerate(prog * (T.bars // len(prog))):
        ch = chord_notes(root, q, oct_) + chord_notes(root, q, oct_ + 1)
        for st, idx in pattern:
            T.tone('arp', ch[idx % len(ch)], bar * 16 + st, length, kind, gain, a=0.004, d=decay, s=0.15, r=0.12)

def bass(T, prog, pattern, gain=0.35, oct_=-2, kind='saw'):
    for bar, (root, q) in enumerate(prog * (T.bars // len(prog))):
        for st, ln, up in pattern:
            T.tone('bass', root + 12 * oct_ + 12 * up, bar * 16 + st, ln, kind, gain, a=0.005, d=0.08, s=0.8, r=0.05)

def lead(T, prog, motif, gain=0.2, oct_=1, kind='square', vib=0.01, only_bars=None):
    for bar, (root, q) in enumerate(prog * (T.bars // len(prog))):
        if only_bars is not None and (bar % 8) not in only_bars: continue
        ch = chord_notes(root, q, oct_) + chord_notes(root, q, oct_ + 1) + chord_notes(root, q, oct_ + 2)
        for st, idx, ln in motif[bar % len(motif)] if isinstance(motif[0], list) else motif:
            T.tone('lead', ch[idx], bar * 16 + st, ln, kind, gain, a=0.02, d=0.2, s=0.7, r=0.2, vib=vib)

def drums(T, kick=(), snare=(), hat=(), openhat=(), tom=(), bars=None, kg=0.9, sg=0.5, hg=0.18):
    for bar in range(T.bars if bars is None else bars):
        for s in kick: T.kick(bar * 16 + s, kg)
        for s in snare: T.snare(bar * 16 + s, sg)
        for s in hat: T.hat(bar * 16 + s, hg)
        for s in openhat: T.hat(bar * 16 + s, hg * 1.3, True)
        for s in tom: T.tom(bar * 16 + s)

# ===================================================== 1. MENU  (A minor, atmosferik, 78 bpm)
T = Track(78, 16)
prog = [(57, 'm7'), (53, 'M7'), (48, 'M'), (55, 'M')]
pad(T, prog, 0.26, -1, 1.2)
arp(T, prog, [(0, 0), (3, 2), (6, 1), (8, 3), (11, 2), (14, 1)], 0.10, 1, 'sine', 3, 0.5)
bass(T, prog, [(0, 12, 0)], 0.28, -2, 'sine')
lead(T, prog, [[(0, 2, 6), (8, 4, 4), (12, 3, 4)], [(0, 3, 8), (10, 2, 6)], [(0, 4, 6), (8, 5, 6)], [(0, 3, 8), (12, 1, 4)]], 0.11, 1, 'tri', 0.015, only_bars=[2, 3, 6, 7])
render(T, {'pad': 1, 'bass': 1, 'arp': 1, 'lead': 1}, (3.2, 0.38), (int(60000 / 78 * 0.75), 0.45, 0.35), name='menu')

# ===================================================== 2. PREPARATION  (D minor, teknologis tenang, 88 bpm)
T = Track(88, 16)
prog = [(50, 'm7'), (46, 'M7'), (53, 'M'), (48, 'M')]
pad(T, prog, 0.16, -1, 0.8, 'tri')
arp(T, prog, [(0, 0), (2, 1), (4, 2), (6, 3), (8, 2), (10, 1), (12, 0), (14, 1)], 0.11, 1, 'tri', 2, 0.16)
bass(T, prog, [(0, 3, 0), (4, 2, 0), (8, 3, 0), (12, 2, 1)], 0.30, -2, 'saw')
drums(T, kick=(0, 8), snare=(), hat=(4, 12), tom=(), kg=0.55, hg=0.12)
lead(T, prog, [[(0, 4, 4), (6, 3, 4), (10, 5, 6)], [(0, 3, 6), (8, 2, 8)]], 0.09, 1, 'sine', 0.012, only_bars=[4, 5, 6, 7])
render(T, {'pad': 1, 'bass': 1, 'arp': 1, 'lead': 1, 'drum': 0.8}, (2.0, 0.28), (int(60000 / 88 * 0.75), 0.4, 0.3), name='preparation')

# ===================================================== 3. GAMEPLAY / EKSPLORASI  (E minor, 108 bpm)
T = Track(108, 16)
prog = [(52, 'm'), (48, 'M'), (55, 'M'), (50, 'M')]
pad(T, prog, 0.17, -1, 0.4)
arp(T, prog, [(i, [0, 1, 2, 3, 2, 1, 4, 2][i // 2]) for i in range(0, 16, 2)], 0.12, 1, 'saw', 2, 0.14)
bass(T, prog, [(0, 3, 0), (4, 2, 0), (6, 2, 0), (8, 3, 0), (12, 2, 0)], 0.30, -2, 'saw')
drums(T, kick=(0, 6, 8), snare=(4, 12), hat=(2, 6, 10, 14), kg=0.65, sg=0.30, hg=0.10)
lead(T, prog, [[(0, 4, 6), (8, 5, 4), (12, 4, 4)], [(0, 3, 6), (8, 4, 6)], [(0, 5, 6), (8, 4, 4), (12, 3, 4)], [(0, 4, 12)]], 0.13, 1, 'square', 0.012, only_bars=[4, 5, 6, 7])
render(T, {'pad': 1, 'bass': 1, 'arp': 1, 'lead': 1, 'drum': 0.85}, (2.0, 0.22), (int(60000 / 108 * 0.75), 0.4, 0.25), name='gameplay')

# ===================================================== 4. PERTEMPURAN SENGIT  (E phrygian-ish, 138 bpm)
T = Track(138, 16)
prog = [(52, 'm'), (53, 'M'), (52, 'm'), (47, 'M')]
pad(T, prog, 0.14, -1, 0.1)
arp(T, prog, [(i, [0, 2, 1, 3, 2, 4, 1, 3][(i // 2) % 8]) for i in range(0, 16, 2)], 0.13, 1, 'saw', 1, 0.10)
bass(T, prog, [(i, 2, 0) for i in range(0, 16, 2)], 0.33, -2, 'saw')
drums(T, kick=(0, 4, 8, 12), snare=(4, 12), hat=tuple(range(0, 16, 2)), openhat=(6, 14), kg=0.75, sg=0.42, hg=0.14)
lead(T, prog, [[(0, 4, 3), (4, 5, 2), (6, 4, 2), (8, 3, 4), (12, 5, 2), (14, 6, 2)], [(0, 5, 4), (6, 4, 2), (8, 3, 4), (12, 2, 4)]], 0.12, 1, 'square', 0.01)
render(T, {'pad': 1, 'bass': 1, 'arp': 1, 'lead': 1, 'drum': 0.9}, (1.5, 0.16), (int(60000 / 138 * 0.75), 0.35, 0.2), name='battle_intense')

# ===================================================== 5. BOSS  (C minor, berat, 150 bpm)
T = Track(150, 16)
prog = [(48, 'm'), (44, 'M'), (46, 'M'), (43, 'M')]
pad(T, prog, 0.2, -1, 0.1, 'saw')
arp(T, prog, [(i, [0, 0, 2, 0, 3, 0, 2, 4][(i // 2) % 8]) for i in range(0, 16, 2)], 0.12, 0, 'saw', 1, 0.09)
bass(T, prog, [(0, 3, 0), (3, 1, 0), (4, 3, 0), (7, 1, 0), (8, 3, 0), (11, 1, 1), (12, 4, 0)], 0.38, -2, 'saw')
drums(T, kick=(0, 3, 8, 10), snare=(4, 12), hat=tuple(range(0, 16, 2)), openhat=(14,), tom=(15,), kg=0.85, sg=0.5, hg=0.12)
lead(T, prog, [[(0, 5, 4), (4, 4, 2), (6, 3, 2), (8, 5, 4), (12, 6, 4)], [(0, 6, 6), (8, 5, 4), (12, 4, 4)]], 0.16, 1, 'saw', 0.012)
render(T, {'pad': 1, 'bass': 1, 'arp': 1, 'lead': 1, 'drum': 1}, (2.4, 0.2), (int(60000 / 150 * 0.75), 0.4, 0.25), name='boss')

# ===================================================== 6. FINAL BOSS  (D minor, epik, 160 bpm, 24 bar)
T = Track(160, 24)
prog = [(50, 'm'), (46, 'M'), (48, 'M'), (45, 'M'), (50, 'm'), (46, 'M'), (53, 'M'), (45, 'd')]
pad(T, prog, 0.22, -1, 0.15, 'saw')
arp(T, prog, [(i, [0, 1, 2, 3, 4, 3, 2, 1][(i // 2) % 8]) for i in range(0, 16, 2)], 0.13, 1, 'saw', 1, 0.08)
bass(T, prog, [(i, 2, 0) for i in range(0, 16, 2)], 0.36, -2, 'saw')
drums(T, kick=(0, 2, 4, 8, 10, 12), snare=(4, 12), hat=tuple(range(0, 16)), openhat=(6, 14), tom=(15,), kg=0.85, sg=0.5, hg=0.09)
lead(T, prog, [[(0, 5, 4), (4, 6, 2), (6, 5, 2), (8, 4, 4), (12, 3, 4)], [(0, 6, 8), (8, 5, 4), (12, 6, 4)], [(0, 4, 4), (4, 5, 4), (8, 6, 8)], [(0, 6, 4), (4, 5, 2), (6, 4, 2), (8, 3, 8)]], 0.17, 1, 'saw', 0.014)
render(T, {'pad': 1, 'bass': 1, 'arp': 1, 'lead': 1, 'drum': 1}, (2.8, 0.22), (int(60000 / 160 * 0.75), 0.4, 0.25), name='final_boss')

# ===================================================== 7. VICTORY  (C major, fanfare, sekali putar ~21 dtk)
T = Track(104, 8)
prog = [(48, 'M'), (55, 'M'), (57, 'm'), (53, 'M'), (48, 'M'), (55, 'M'), (53, 'M'), (48, 'M')]
for bar, (root, q) in enumerate(prog):
    for m in chord_notes(root, q, 0):
        T.tone('pad', m, bar * 16, 16, 'saw', 0.2, a=0.1, d=0.3, s=0.8, r=0.5, det=0.004)
motif = [[(0, 2, 4), (4, 4, 4), (8, 5, 8)], [(0, 3, 4), (4, 5, 4), (8, 4, 8)], [(0, 4, 4), (4, 5, 4), (8, 3, 8)], [(0, 2, 4), (4, 3, 4), (8, 4, 8)],
         [(0, 4, 4), (4, 5, 4), (8, 6, 4), (12, 5, 4)], [(0, 6, 8), (8, 5, 8)], [(0, 5, 4), (4, 4, 4), (8, 3, 8)], [(0, 4, 12)]]
for bar, (root, q) in enumerate(prog):
    ch = chord_notes(root, q, 1) + chord_notes(root, q, 2) + chord_notes(root, q, 3)
    for st, idx, ln in motif[bar]:
        T.tone('lead', ch[idx], bar * 16 + st, ln, 'saw', 0.17, a=0.02, d=0.2, s=0.7, r=0.3, vib=0.012)
bass(T, prog, [(0, 4, 0), (8, 4, 0)], 0.32, -2, 'saw')
arp(T, prog, [(i, [0, 1, 2, 3][(i // 2) % 4]) for i in range(0, 16, 2)], 0.08, 1, 'tri', 2, 0.2)
drums(T, kick=(0, 8), snare=(4, 12), hat=(2, 6, 10, 14), kg=0.6, sg=0.3, hg=0.1)
render(T, {'pad': 1, 'bass': 1, 'arp': 1, 'lead': 1, 'drum': 0.9}, once=True, name='victory')

# ===================================================== 8. GAME OVER  (A minor turun, sekali putar ~21 dtk)
T = Track(56, 5)
prog = [(57, 'm'), (53, 'M'), (50, 'm'), (52, 'M'), (45, 'm')]
for bar, (root, q) in enumerate(prog):
    for m in chord_notes(root, q, -1):
        T.tone('pad', m, bar * 16, 18, 'saw', 0.2, a=1.0, d=0.5, s=0.8, r=2.0, det=0.005)
motif = [[(0, 4, 8), (8, 3, 8)], [(0, 3, 8), (8, 2, 8)], [(0, 3, 8), (8, 1, 8)], [(0, 2, 8), (8, 1, 8)], [(0, 1, 16)]]
for bar, (root, q) in enumerate(prog):
    ch = chord_notes(root, q, 1) + chord_notes(root, q, 2) + chord_notes(root, q, 3)
    for st, idx, ln in motif[bar]:
        T.tone('lead', ch[idx], bar * 16 + st, ln, 'tri', 0.17, a=0.05, d=0.4, s=0.6, r=0.8, vib=0.02)
bass(T, prog, [(0, 16, 0)], 0.3, -2, 'sine')
T.tom(0, 38, 0.7); T.tom(16, 38, 0.5)
out = np.zeros(T.N + 4 * SR)
tmp = np.zeros(T.N)
for k, g in {'pad': 1, 'bass': 1, 'lead': 1, 'drum': 0.8}.items(): tmp += T.buf[k] * g
out[:T.N] = tmp
out = reverb(np.concatenate([tmp, np.zeros(4 * SR)]), 4.0, 0.45)
write_wav('game_over', out, once=True)
