## Ringkasan perubahan

<!-- Apa yang berubah dan kenapa. Tautkan issue: Closes #... -->

## Penggunaan AI

- [ ] Bagian yang dibuat/diubah dengan bantuan AI: ...
- [ ] Model yang dipakai lokal / disetujui perusahaan (mis. Ollama `qwen2.5-coder:7b`), bukan layanan publik
- [ ] Saya sudah membaca & memahami setiap baris kode dari AI dan bisa menjelaskannya
- [ ] Tidak ada secret / data produksi / data pribadi yang dikirim ke prompt (sudah lewat redaksi)
- [ ] Saran AI sudah diklasifikasi (VALID / BERISIKO / HALUSINASI) beserta alasan — tautan review: `/api/v1/reviews/{id}`

## Checklist reviewer (manusia)

- [ ] Test unit & integration ditambahkan dan hijau
- [ ] Batas transaksi & locking sudah benar
- [ ] Tidak ada N+1 / query tanpa index
- [ ] Validasi input & otorisasi (`@PreAuthorize`) ada
- [ ] Uang memakai `BigDecimal`, bukan `double`
- [ ] Tidak ada dependency baru yang tidak dikenal (cek SCA)
- [ ] Tidak ada method/API yang "dikarang" AI (halusinasi) — sudah dicek ke codebase/dokumentasi

> Branch protection: minimal 1 approval manusia, status check CI wajib hijau, **tidak ada auto-merge berdasarkan approval AI**.
