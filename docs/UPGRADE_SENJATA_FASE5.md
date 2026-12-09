# Upgrade Senjata Armada (Fase 5)

Semua angka di bawah dihitung oleh `fleet/WeaponProfile` — kelas yang **sama** dipakai `FleetCombat` saat menembak dan Fleet Command Center saat menampilkan "Sekarang vs Level Berikut". Tidak ada angka yang hanya tampilan.

**Aturan:** level senjata 1–5 per kapal; syarat level kapal = level senjata + 1; biaya (Scrap Metal / Energy Core / Weapon Chip) dipotong hanya jika upgrade benar-benar terjadi; **tanpa cooldown**; tersimpan di profil (`campaign`) dan checkpoint; data Fase 4 (4 field) tetap bisa dimuat (level senjata = 1).
Rumus biaya naik dari level w ke w+1: Scrap = round((30+30·w) × pengali tipe) [Wingman 1.0, Guardian 1.1, Bomber/Clone 1.25, Squadron 1.3]; Energy Core = max(0, w−2); Weapon Chip = 1,1,2,3.

**Karakter per kapal:** Wingman = laju tembak + laras ganda di Lv5; Guardian = sinar aegis menyebar (2 peluru Lv3, 3 peluru Lv4) + serapan damage pemain naik; Bomber = damage besar, tembus armor dan banyak target, 2 peluru plasma di Lv5; Clone = menyalin senjata pemain (+1 peluru di Lv3, lebih cepat di Lv5); Squadron = salvo banyak peluru (3 di Lv3, 4 di Lv5) + pulsa penyembuh lebih kuat.

DPS di tabel = damage × peluru / jeda pada tier senjata pemain NORMAL, sebelum armor musuh.


### FIGHTER_WINGMAN  (dmg dasar kapal lv1=9)

| Lv senjata | Damage/peluru | Jeda (s) | Peluru/salvo | Tembus armor | Tembus target | Bonus khusus | DPS (tier NORMAL) | Biaya ke level ini (SM/EC/WC) |
|---|---|---|---|---|---|---|---|---|
| 1 | 9 | 0.30 | 1 | 10% | 0 | - | 30.0 | - |
| 2 | 10 | 0.27 | 1 | 15% | 0 | - | 37.0 | [60, 0, 1] |
| 3 | 11 | 0.24 | 1 | 20% | 0 | - | 45.3 | [90, 0, 1] |
| 4 | 12 | 0.22 | 1 | 25% | 0 | - | 54.9 | [120, 1, 2] |
| 5 | 13 | 0.20 | 2 | 30% | 0 | - | 132.1 | [150, 2, 3] |

### GUARDIAN_SHIP  (dmg dasar kapal lv1=7)

| Lv senjata | Damage/peluru | Jeda (s) | Peluru/salvo | Tembus armor | Tembus target | Bonus khusus | DPS (tier NORMAL) | Biaya ke level ini (SM/EC/WC) |
|---|---|---|---|---|---|---|---|---|
| 1 | 7 | 0.65 | 1 | 25% | 0 | - | 10.8 | - |
| 2 | 8 | 0.60 | 1 | 30% | 0 | serap +3% | 13.2 | [66, 0, 1] |
| 3 | 10 | 0.56 | 2 | 35% | 0 | serap +6% | 35.6 | [99, 0, 1] |
| 4 | 11 | 0.52 | 3 | 40% | 0 | serap +9% | 63.1 | [132, 1, 2] |
| 5 | 12 | 0.49 | 3 | 45% | 0 | serap +12% | 74.0 | [165, 2, 3] |

### BOMBER_SUPPORT  (dmg dasar kapal lv1=36)

| Lv senjata | Damage/peluru | Jeda (s) | Peluru/salvo | Tembus armor | Tembus target | Bonus khusus | DPS (tier NORMAL) | Biaya ke level ini (SM/EC/WC) |
|---|---|---|---|---|---|---|---|---|
| 1 | 36 | 1.50 | 1 | 45% | 3 | - | 24.0 | - |
| 2 | 43 | 1.38 | 1 | 50% | 3 | - | 31.2 | [75, 0, 1] |
| 3 | 50 | 1.27 | 1 | 55% | 4 | - | 39.4 | [113, 0, 1] |
| 4 | 58 | 1.17 | 1 | 60% | 4 | - | 49.7 | [150, 1, 2] |
| 5 | 65 | 1.07 | 2 | 65% | 4 | - | 121.0 | [188, 2, 3] |

### CLONE_SHIP  (dmg dasar kapal lv1=11)

| Lv senjata | Damage/peluru | Jeda (s) | Peluru/salvo | Tembus armor | Tembus target | Bonus khusus | DPS (tier NORMAL) | Biaya ke level ini (SM/EC/WC) |
|---|---|---|---|---|---|---|---|---|
| 1 | 9 | 0.38 | 1 | 10% | 0 | - | 23.7 | - |
| 2 | 10 | 0.36 | 1 | 14% | 0 | - | 27.4 | [75, 0, 1] |
| 3 | 11 | 0.35 | 2 | 18% | 0 | - | 62.8 | [113, 0, 1] |
| 4 | 11 | 0.34 | 2 | 22% | 0 | - | 65.4 | [150, 1, 2] |
| 5 | 12 | 0.28 | 2 | 26% | 0 | - | 85.7 | [188, 2, 3] |

### SQUADRON_SUPPORT  (dmg dasar kapal lv1=11)

| Lv senjata | Damage/peluru | Jeda (s) | Peluru/salvo | Tembus armor | Tembus target | Bonus khusus | DPS (tier NORMAL) | Biaya ke level ini (SM/EC/WC) |
|---|---|---|---|---|---|---|---|---|
| 1 | 11 | 0.55 | 2 | 15% | 0 | - | 40.0 | - |
| 2 | 12 | 0.52 | 2 | 19% | 0 | heal +2% HP | 45.9 | [78, 0, 1] |
| 3 | 13 | 0.50 | 3 | 23% | 0 | heal +4% HP | 78.6 | [117, 0, 1] |
| 4 | 14 | 0.47 | 3 | 27% | 0 | heal +6% HP | 89.1 | [156, 1, 2] |
| 5 | 15 | 0.45 | 4 | 31% | 0 | heal +8% HP | 133.9 | [195, 2, 3] |
