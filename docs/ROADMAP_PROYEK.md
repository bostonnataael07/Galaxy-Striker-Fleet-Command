# Roadmap Galaxy Striker (dasar: Master Plan 12 fase + laporan fase 1–6)

Catatan sumber: Master Plan hanya mendefinisikan **12 fase** (tidak ada fase di luar 12). Nama fase 7–12 di bawah berasal dari urutan Master Plan; isi rincinya adalah penjelasan saya dalam bahasa sederhana. Karena banyak fitur ditarik maju (revisi besar, lore, profil, Fleet Command Center, musik), beberapa tugas fase 7–11 sudah sebagian terkerjakan; itu ditandai.

## A. Posisi sekarang
- Total fase: **12** (rencana awal selesai di Fase 12; tidak ada perubahan).
- Selesai: Fase 1–5. **Fase 6 selesai dengan paket ini.** Berjalan berikutnya: Fase 7.
- Sisa setelah Fase 6: **6 fase** (7–12).

## B. Fase berikutnya
| Fase | Tujuan | Fitur baru | Dikembangkan / diperbaiki | Hasil akhir |
|---|---|---|---|---|
| 7 – Repair & Upgrade | Semua perawatan dan penguatan terpusat dan jelas | Toko perlengkapan: perlindungan/armor pesawat utama, item pakai-habis; panel Inventory | Fleet Command Center (perbaikan/latih/upgrade sudah ada); harga dan peringatan biaya | Pemain bisa menyiapkan pesawat dan armada dari satu tempat dengan biaya yang selalu terlihat |
| 8 – Reward & Progression | Hadiah yang terasa bermakna | Layar pilih 1 dari 3 hadiah acak setelah wave; hadiah boss khusus | Reward wave/bonus (Fase 6); EXP armada | Tiap wave memberi pilihan, progres terasa naik |
| 9 – Database & Save | Penyimpanan kuat dan opsional MySQL | DAO MySQL berfungsi (pemain, skor, save); slot save | Save lokal (profil, kampanye, foto) tetap jadi default; migrasi data lama | Game jalan penuh tanpa MySQL; dengan MySQL skor dan save tersimpan online-lokal |
| 10 – UI, Animasi, Audio | Poles tampilan dan suara | Transisi/animasi menu, skala UI, pemetaan ulang tombol; uji dengar semua audio | HUD/panel yang sudah ada; musik 7 tema | Tampilan konsisten di semua resolusi, audio sudah didengar dan diatur |
| 11 – Testing & Balancing | Kualitas dan keseimbangan akhir | Mode uji otomatis 15 wave × 2 difficulty; laporan balancing | Simulasi bot (Fase 6); uji main manusia | Angka damage/ekonomi disetel berdasarkan uji main nyata |
| 12 – Integrasi & Build Final | Rilis | Paket final, panduan, kredit lengkap | Clean and Build NetBeans JDK 17 asli, JUnit 5 asli | Proyek final siap dikumpulkan |

## C. Audit fitur besar
- **Selesai:** 15 wave + 2 boss, armada 5 tipe + EXP/level + rekrutmen bertahap, upgrade senjata, Fleet Command Center, Field Manual & lore novel, profil + statistik + **foto profil (Fase 6)**, achievement, bestiary, save + checkpoint + cadangan, ID/EN, skill tanpa cooldown, shield tanpa regen, reinforcement, pengaturan, musik, ikon resource asli di HUD/panel (Fase 6), Clone tersinkron dan Squadron Area Bombardment (Fase 6).
- **Ada tapi belum lengkap:** MySQL/DAO (masih kerangka), layar pilih hadiah 3 acak dan Inventory (RewardPanel/InventoryPanel masih kerangka), toko perlengkapan pesawat utama, Credits (rapikan teks kecil; struktur dan info lisensi dipertahankan), foto profil baru tampil di Profil (bukan di menu/Preparation).
- **Belum dikerjakan:** skala UI, pemetaan ulang tombol, skin kapal pilihan (pratinjau saja).
- **Perlu pengujian tambahan:** audio belum pernah didengar (sandbox tanpa perangkat suara); dialog pemilih file foto belum diuji di jendela asli (hanya logikanya); JUnit 5 asli dan Ant Clean and Build belum pernah dijalankan; balancing belum diuji pemain manusia.

## D. Kriteria proyek final
Semua wave dan boss berjalan tanpa crash di Easy dan Hard; setiap kapal punya fungsi jelas; ekonomi dan progres seimbang menurut uji main; save/load stabil termasuk data lama; semua menu berfungsi; UI/aset visual selesai; audio selesai dan didengar; Clean and Build JDK 17 + semua tes JUnit 5 asli lulus; dokumentasi, kredit dan laporan akhir lengkap.

## E. Fitur tambahan
- **Sudah di Master Plan:** database, layar hadiah, inventaris, audio final, UI akhir.
- **Rekomendasi tambahan (prioritas sedang):** skala UI, pemetaan ulang tombol, mode latihan/tutorial ulang dari menu, foto profil di menu dan Preparation (dampak kecil, mudah).
- **Tidak layak ditambah:** multiplayer/online dan editor level; di luar lingkup tugas PBO dan berisiko besar terhadap jadwal.
