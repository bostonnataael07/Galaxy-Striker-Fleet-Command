# Ekonomi Fase 5 — audit dan penyeimbangan

## Masalah (laporan pemain)
Harga terasa mahal dan resource terlalu sedikit. Pada Fase 4: reward wave hanya 10+3·wave Scrap, Weapon Chip hanya tiap 4 wave (padahal dipakai latihan dan kini upgrade senjata), Repair Module tiap 3 wave, dan loot musuh kecil (Scout 4 Scrap, Elite 12).

## Perubahan (alasan: pemasukan harus mengikuti kebutuhan yang kini bertambah — latihan + upgrade senjata)
| Item | Fase 4 | Fase 5 |
|---|---|---|
| Reward wave: Scrap | 10 + 3·wave | 30 + 8·wave |
| Reward wave: Weapon Chip | 1 tiap 4 wave | 1 tiap wave (2 di wave genap) |
| Reward wave: Repair Module | 1 tiap 3 wave | 1 tiap wave (2 tiap kelipatan 3) |
| Reward wave: Energy Core | wave genap | wave genap (tetap) |
| Hadiah boss wave 10 | — | +60 Scrap, +3 Chip, +2 Energy Core, +2 Repair Module |
| Resource awal | Hard 30 SM, 1 RM; Easy 60 SM, 2 RM | Hard 50 SM, 2 RM (+3 EC, 2 WC); Easy 80 SM, 3 RM (+4 EC, 4 WC) |
| Biaya repair | 10 Scrap + modul | 8 Scrap + modul |
| Dasar Reinforcement | 20 Scrap | 16 Scrap (+naik per level kapal, tetap dilihat sebelum dipanggil) |
| Loot Scrap per drop | Interceptor 4 / Phantom 5 / Bomber 6 / Heavy 8 / Elite 12 | Interceptor 6 / Phantom 7 / Bomber 9 / Heavy 12 / Elite 16; peluang Weapon Chip dari Phantom, Bomber, Heavy, Elite naik |
| Upgrade senjata | tidak ada | 30–180 Scrap (+Energy Core dari Lv4, +1–3 Chip) — lihat `UPGRADE_SENJATA_FASE5.md` |

Yang sengaja **tidak** diturunkan: harga rekrut (70/80/120/100 Scrap) dan biaya latihan (15 Scrap × level + 1 Chip) — agar tetap ada keputusan strategis (beli kapal baru vs upgrade vs repair).

## Simulasi (EconSim — pemasukan nyata dari jadwal wave + loot Monte-Carlo, pickup 85%)
Hasil lengkap: `hasil_simulasi_ekonomi.txt`. Ringkasan (wave 1–14):

| Kebijakan | Easy | Hard |
|---|---|---|
| Satu armada (solo) | 4 upgrade, 10 latihan, 0 kekurangan | sama |
| Armada berkembang normal | 13 upgrade, 15 latihan, 4 rekrut, 0 kekurangan | 11 upgrade, 14 latihan, 4 rekrut, 0 kekurangan |
| Sering rusak (banyak repair/reinforce) | 6 upgrade, 12 latihan, 29 repair, 12 reinforce, **5 pembelian gagal** | 3 upgrade, 7 latihan, 28 repair, 13 reinforce, **5 gagal** |
| Pengejar upgrade | 13 upgrade, 18 latihan | 11 upgrade, 14 latihan |
| Menghadapi boss (kerusakan berat) | 5 upgrade, 11 latihan, 18 repair, 18 reinforce, **10 gagal** | 2 upgrade, 7 latihan, 13 repair, 18 reinforce, **15 gagal** |

## Penilaian jujur
- Perkembangan normal dan solo cukup: pemain yang bermain baik bisa membeli semua rekrutan dan upgrade penting tepat waktu.
- Pemain yang rusak parah (terutama Hard di sekitar wave 10–14) **masih kekurangan resource** untuk repair + reinforce + upgrade sekaligus; itu disengaja sebagai tekanan strategis, tetapi angka "gagal" 10–15 di skenario boss/Hard menunjukkan Hard di bagian akhir bisa terasa ketat. Belum diuji oleh pemain manusia; mungkin perlu penyesuaian setelah uji main Anda.
- Model ini adalah simulasi kebijakan tetap, bukan pemain sungguhan.
