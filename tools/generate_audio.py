#!/usr/bin/env python3
"""
Membuat seluruh efek suara Galaxy Striker secara sintetis (numpy) -> WAV PCM 16-bit mono 44.1 kHz.
Semua suara dibangkitkan dari rumus gelombang (sinus/noise/envelope) oleh skrip ini, jadi ORISINAL dan bebas
hak cipta (lihat docs/AUDIO_LISENSI.md). Jalankan ulang untuk mengubah desain suara:
    python3 tools/generate_audio.py
"""
import os, wave
import numpy as np

SR = 44100
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'resources', 'sounds')
rng = np.random.default_rng(1234)

def t_(d): return np.arange(int(SR * d)) / SR
def env(d, attack=0.004, decay=6.0):
    t = t_(d); e = np.exp(-decay * t / d * 1.0); a = np.minimum(1, t / max(attack, 1e-4)); return e * a
def sweep(f0, f1, d, power=1.0):
    t = t_(d); f = f0 + (f1 - f0) * (t / d) ** power
    return np.sin(2 * np.pi * np.cumsum(f) / SR)
def saw(f0, f1, d):
    t = t_(d); f = f0 + (f1 - f0) * (t / d); ph = (np.cumsum(f) / SR) % 1.0; return 2 * ph - 1
def square(f0, f1, d):
    return np.sign(sweep(f0, f1, d))
def noise(d): return rng.standard_normal(int(SR * d))
def lowpass(x, cutoff):
    # filter satu-kutub sederhana; cutoff boleh array (Hz) yang berubah terhadap waktu
    c = np.broadcast_to(np.asarray(cutoff, dtype=float), x.shape)
    a = 1 - np.exp(-2 * np.pi * c / SR); y = np.zeros_like(x); s = 0.0
    for i in range(len(x)): s += a[i] * (x[i] - s); y[i] = s
    return y
def note(freq, d, decay=5.0, harm=(1, 0.3, 0.1)):
    t = t_(d); x = sum(h * np.sin(2 * np.pi * freq * (k + 1) * t) for k, h in enumerate(harm)); return x * env(d, 0.005, decay)
def mix(*parts):
    n = max(len(p) for p in parts); out = np.zeros(n)
    for p in parts: out[:len(p)] += p
    return out
def place(base, x, at):
    i = int(at * SR); n = min(len(x), len(base) - i)
    if n > 0: base[i:i + n] += x[:n]
def fade(x, ms=6):
    n = int(SR * ms / 1000); x = x.copy(); x[:n] *= np.linspace(0, 1, n); x[-n:] *= np.linspace(1, 0, n); return x
def save(name, x, peak=0.8):
    x = fade(x / (np.max(np.abs(x)) + 1e-9) * peak)
    path = os.path.join(OUT, name + '.wav'); os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 32767).astype('<i2').tobytes())
    print(f'{name}.wav  {len(x)/SR:.2f}s')

# ---------------- UI ----------------
save('ui/hover', sweep(1800, 2200, 0.05) * env(0.05, 0.002, 7), 0.25)
save('ui/click', mix(sweep(1500, 900, 0.07) * env(0.07, 0.001, 7), 0.4 * sweep(3000, 2000, 0.04) * env(0.04, 0.001, 8)), 0.55)
save('ui/open', sweep(300, 1100, 0.22, 1.5) * env(0.22, 0.01, 3.5), 0.5)
save('ui/close', sweep(1100, 300, 0.2, 1.2) * env(0.2, 0.005, 4), 0.5)
d = 0.28; deny = np.zeros(int(SR * d)); place(deny, square(170, 150, 0.12) * env(0.12, 0.002, 4), 0); place(deny, square(150, 120, 0.14) * env(0.14, 0.002, 4), 0.13); save('ui/deny', lowpass(deny, 1400), 0.5)
d = 0.9; rew = np.zeros(int(SR * d))
for i, f in enumerate([523.25, 659.25, 783.99, 1046.5]): place(rew, note(f, 0.5, 4), i * 0.09)
save('ui/reward', rew, 0.6)

# ---------------- Pemain ----------------
x = mix(sweep(1500, 260, 0.16, 0.8) * env(0.16, 0.002, 7), 0.35 * square(1000, 300, 0.16) * env(0.16, 0.002, 9)); save('player/laser', x, 0.5)
x = mix(sweep(520, 110, 0.32, 0.7) * env(0.32, 0.004, 4.5), 0.5 * sweep(260, 60, 0.32) * env(0.32, 0.004, 4),
        0.25 * lowpass(noise(0.32), 3000) * env(0.32, 0.002, 6)); save('player/plasma', x, 0.65)
x = mix(lowpass(noise(0.4), np.linspace(4000, 300, int(SR * 0.4))) * env(0.4, 0.001, 6), 0.9 * sweep(140, 45, 0.4) * env(0.4, 0.001, 5)); save('player/damage', x, 0.8)
d = 1.5; ult = np.zeros(int(SR * d)); place(ult, sweep(80, 1000, 0.8, 2.0) * np.minimum(1, t_(0.8) / 0.8), 0)
place(ult, mix(lowpass(noise(0.9), np.linspace(5000, 200, int(SR * 0.9))) * env(0.9, 0.002, 4), sweep(90, 30, 0.9) * env(0.9, 0.002, 3)), 0.7); save('player/ultimate', ult, 0.85)

# ---------------- Efek ----------------
d = 1.0; save('effects/explosion', mix(lowpass(noise(d), np.linspace(6000, 150, int(SR * d))) * env(d, 0.002, 5),
        sweep(85, 28, d) * env(d, 0.003, 4), 0.3 * lowpass(noise(d), 900) * env(d, 0.05, 3)), 0.85)
d = 0.7; t = t_(d); trem = 0.6 + 0.4 * np.sin(2 * np.pi * 14 * t)
save('effects/shield', mix(sweep(300, 1300, d, 1.4) * trem * env(d, 0.02, 2.5), 0.4 * sweep(600, 2600, d, 1.4) * env(d, 0.02, 3)), 0.55)

# ---------------- Musuh & boss ----------------
save('enemies/laser', mix(saw(760, 210, 0.2) * env(0.2, 0.003, 6) * 0.5, sweep(980, 260, 0.2) * env(0.2, 0.003, 6) * 0.4), 0.38)
d = 0.8; save('bosses/attack', lowpass(mix(saw(110, 55, d) * env(d, 0.01, 3.5), lowpass(noise(d), 1500) * env(d, 0.02, 4) * 0.5, sweep(220, 70, d) * 0.5 * env(d, 0.01, 3)), 2500), 0.75)
d = 2.6; t = t_(d); drone = np.sin(2 * np.pi * 55 * t) + 0.7 * np.sin(2 * np.pi * 55.7 * t) + 0.4 * np.sin(2 * np.pi * 110 * t)
swell = np.minimum(1, t / 1.6) * np.exp(-np.maximum(0, t - 1.9) * 3)
horn = saw(110, 220, d) * 0.35 * swell; save('bosses/arrival', lowpass(drone * 0.6 * swell + horn, 1800) + 0.4 * lowpass(noise(d), 300) * swell, 0.8)

# ---------------- Armada & item ----------------
d = 0.3; fa = np.zeros(int(SR * d)); place(fa, note(880, 0.12, 8, (1, 0.2)), 0); place(fa, note(1175, 0.12, 8, (1, 0.2)), 0.07); save('fleet/attack', fa, 0.4)
d = 0.9; fr = np.zeros(int(SR * d))
for i, f in enumerate([523.25, 659.25, 783.99]): place(fr, note(f, 0.45, 4.5, (1, 0.15)), i * 0.12)
save('fleet/repair', fr, 0.55)
d = 0.8; up = np.zeros(int(SR * d))
for i, f in enumerate([392, 523.25, 659.25, 783.99, 1046.5]): place(up, note(f, 0.3, 5, (1, 0.35, 0.15)), i * 0.07)
save('items/upgrade', up, 0.6)
d = 0.25; pk = np.zeros(int(SR * d)); place(pk, note(880, 0.12, 7, (1, 0.2)), 0); place(pk, note(1320, 0.16, 7, (1, 0.2)), 0.06); save('items/pickup', pk, 0.5)

# ---------------- Hasil ----------------
d = 2.6; vic = np.zeros(int(SR * d))
for i, f in enumerate([392, 523.25, 659.25, 783.99, 1046.5]): place(vic, note(f, 0.55, 3, (1, 0.4, 0.2)), i * 0.16)
for f in (523.25, 659.25, 783.99, 1046.5): place(vic, note(f, 1.5, 1.8, (1, 0.3, 0.15)) * 0.6, 0.85)
save('results/victory', vic, 0.7)
d = 2.4; go = np.zeros(int(SR * d))
for i, f in enumerate([392, 349.23, 311.13, 261.63]): place(go, note(f, 0.7, 3, (1, 0.5, 0.3)), i * 0.34)
place(go, lowpass(saw(65, 40, 1.4), 600) * env(1.4, 0.01, 2.2) * 0.8, 1.0); save('results/game_over', go, 0.7)
