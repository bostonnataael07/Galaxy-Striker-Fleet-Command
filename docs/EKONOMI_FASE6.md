# Ekonomi Fase 6 — drop, bonus, harga

## Masalah
Setelah Fase 5, Scrap Metal sudah umum, tetapi Energy Core, Repair Module dan Weapon Chip masih langka: drop saling menyingkirkan (satu musuh hanya bisa menjatuhkan SATU jenis), bonus boss kecil, dan harga beberapa aksi tidak sebanding.

## Perubahan drop (LootManager.rollResources)
- Tiap resource dilempar **terpisah**, jadi satu musuh bisa menjatuhkan lebih dari satu jenis.
- Peluang berbeda per tipe musuh (Scrap umum; Energy Core dari Phantom/Elite; Repair Module dari Heavy/Bomber; Weapon Chip dari Elite/Heavy):

| Musuh | Scrap (jumlah) | Energy Core | Repair Module | Weapon Chip |
|---|---|---|---|---|
| Scout Fighter | 45% (4) | 1% | 1% | 0% |
| Interceptor | 55% (6) | 14% | 4% | 1% |
| Bomber | 70% (9) | 8% | 22% | 8% |
| Phantom | 72% (7) | 40% | 10% | 10% |
| Heavy Cruiser | 90% (12) | 20% | 35% | 25% |
| Elite Guardian | 95% (16) | 45% | 25% | 45% |

- Pengali: difficulty (Easy ×1,25 / Hard ×0,80) dan wave (+2,5% per wave, maks +30%).
- **Pity**: setelah 14/16/18 kill tanpa Energy Core/Repair Module/Weapon Chip, peluangnya naik 4% per kill (maks +30%) dan di-reset begitu jatuh.

## Bonus wave dan boss (StageManager.rewardFor)
Reward Scrap per wave tidak berubah (30 + 8·wave); yang naik adalah resource langka.
| | Fase 5 | Fase 6 |
|---|---|---|
| Energy Core per wave | hanya wave genap: 1 | tiap wave ≥ 2: 1 (+1 di wave kelipatan 4) |
| Weapon Chip per wave | 1 (2 di wave genap) | 1 (+1 di wave genap, +1 di kelipatan 5) |
| Repair Module per wave | 1 (2 di kelipatan 3) | 1 (2 di kelipatan 3) — tetap |
| Wave selesai tanpa kehilangan nyawa | — | +1 Energy Core, +1 Repair Module |
| Boss wave 10 | +60 SM, +3 WC, +2 EC, +2 RM | +80 SM, +4 WC, +3 EC, +3 RM |
| Wave 15 (penutup) | — | +120 SM, +5 WC, +4 EC, +4 RM |
| Resource awal Easy (SM/EC/RM/WC) | 80/4/3/4 | 90/5/4/5 |
| Resource awal Hard | 50/3/2/2 | 60/4/3/3 |

## Harga (nilai Fase 5 diambil dari EKONOMI_FASE5.md)
| Item | Fase 5 | Fase 6 |
|---|---|---|
| Perbaikan kapal | 8 SM + 1 RM | 5 SM + 1 RM |
| Latihan | 15 SM × level + 1 WC | 10 SM × level + 1 WC (EXP +35) |
| Dasar Reinforcement | 16 SM + 30% harga rekrut | 12 SM + 30% harga rekrut (kenaikan per level 0,30) |
| Rekrut Guardian / Bomber / Clone / Squadron | 70 / 80 / 120 / 100 | 55 / 65 / 95 / 85 |
| Upgrade senjata (SM) | 30–180 | (20 + 22·level senjata) × pengali kapal |
| Upgrade senjata (WC) | 1–3 | 1,1,2,2 per level (naik dari level 1→5) |
Clone Ship tidak lagi punya upgrade senjata sendiri (mengikuti senjata pemain).

## Simulasi (tools/EconSim.java, wave 1–14, pickup 85%). Hasil lengkap: `hasil_simulasi_ekonomi.txt` (Fase 6) dan `hasil_simulasi_ekonomi_fase5.txt` (baseline)
| Kebijakan | Fase 5 Easy | Fase 6 Easy | Fase 5 Hard | Fase 6 Hard |
|---|---|---|---|---|
| Solo | 4 upg, 10 latih, 0 gagal | sama | sama | sama |
| Normal | 13 upg, 15 latih, 0 gagal | 13 upg, 24 latih, 0 gagal | 11 upg, 14 latih, 0 | 12 upg, 18 latih, 0 |
| Sering rusak | 6 upg, 12 latih, **5 gagal** | 13 upg, 22 latih, **0 gagal** | 3 upg, 7 latih, **5 gagal** | 12 upg, 18 latih, **0 gagal** |
| Pengejar upgrade | 13 upg, 18 latih | 14 upg, 28 latih | 11 upg, 14 latih | 13 upg, 22 latih |
| Melawan boss | 5 upg, 11 latih, **10 gagal** | 8 upg, 14 latih, **3 gagal** | 2 upg, 7 latih, **15 gagal** | 8 upg, 10 latih, **3 gagal** |

## Catatan jujur
- Simulasi adalah kebijakan tetap, bukan pemain manusia. Weapon Chip tetap terbatas (itu disengaja); Energy Core dan Repair Module kini cenderung menumpuk bila pemain jarang memakai skill, sehingga mungkin perlu diturunkan lagi setelah uji main Anda.
