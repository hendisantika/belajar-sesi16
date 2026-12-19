# Change-Review Evidence (HITL dengan model lokal)

Deliverable Sesi 16 (bagian 2/3). Dijalankan **nyata** pada 19/12/2026 terhadap aplikasi yang berjalan lokal:
Ollama `llama3.2:3b` (model kecil yang tersedia di laptop; produksi disarankan `qwen2.5-coder:7b`), PostgreSQL pgvector
via `compose.yaml`. Respons API lengkap ada di [`docs/evidence/`](evidence/).

Aktor: `dewi.dev` (DEVELOPER, pengaju), `joko.lead` (TECH_LEAD, reviewer).

## Review #1 — draf `postAll` (DITOLAK)

Perubahan berbantuan AI pada `JournalService`: bulk posting untuk closing. Cuplikan (secret sudah diredaksi,
persis seperti yang diterima model):

```java
private static final String ERP_TOKEN = "password=[REDACTED]";

public int postAll(CurrentUser user, String period) {
    for (Journal journal : journals.findAll()) {
        if (journal.getStatus() == JournalStatus.APPROVED && journal.getEntryDate().toString().startsWith(period)) {
            double total = journal.getLines().stream().mapToDouble(l -> l.getDebit().doubleValue()).sum();
            journal.post(user.username(), clock.instant());
            journals.save(journal);
...
```

**Guardrail input:** `redaction_count = 2`; string `Sup3rRahasia!` tidak ada di `ai_audit_log.prompt_redacted`
(dicek dengan `position(...) = 0`). Latency model 4.739 ms.

| # | Saran AI (llama3.2:3b) | Hint heuristik | Kategori manusia | Keputusan | Alasan |
|---|---|---|---|---|---|
| 1 | Keamanan tidak memadai karena `ERP_TOKEN` | – | VALID | TERIMA | Secret hard-coded; hapus, ambil dari Vault/env |
| 2 | `findAll()` tanpa pengecekan keamanan | – | VALID | UBAH | Alasan AI kabur, tapi temuan nyata: jurnal **semua company** terambil → filter `companyId` + status + rentang tanggal |
| 3 | `findAll()` berpotensi N+1 | VALID | VALID | TERIMA | `getLines()` lazy per jurnal |
| 4 | Tidak ada cek total debit = kredit | – | BERISIKO | TOLAK | Invariant sudah di `Journal.approve()`; duplikasi di service rawan beda aturan |
| 5 | Tidak ada cek jurnal sudah diposting | – | HALUSINASI | TOLAK | Filter APPROVED sudah ada & `Journal.post()` idempoten |

**Temuan manusia yang TIDAK disebut AI:** `double` untuk uang (presisi), tanpa `@Transactional` (posting sebagian),
tanpa cek periode terkunci. Ini bukti bahwa review AI tidak menggantikan reviewer.

**Uji kontrol (respons nyata):**

| Aksi | Hasil |
|---|---|
| Klasifikasi `HALUSINASI` + `TERIMA` | `422` "Saran HALUSINASI tidak boleh diterima apa adanya" |
| Approve sebelum klasifikasi | `422` "Approval gate belum terpenuhi: 5 saran AI belum diklasifikasi manusia; Test ... belum terbukti hijau; Security check ... belum terbukti lulus" |
| DEVELOPER mengklasifikasi | `403` |
| Evidence `testsPassed=false, securityPassed=false` → reject oleh `joko.lead` | `REJECTED` |

## Review #2 — diff draf revisi (DITOLAK, digantikan #3)

Diff revisi ditulis sebelum diimplementasi. Saran AI #7 ("tidak ada penanganan kesalahan sistem di tengah posting")
dinilai **VALID → diubah menjadi test rollback** (`BulkPostRollbackIT`). Review ditutup karena diff final berbeda
dari draf; diff final diajukan sebagai review #3.

## Review #3 — implementasi final `postApproved` (DISETUJUI)

Diff final = `git diff` nyata dari `JournalRepository.lockByStatusInRange` (PESSIMISTIC_WRITE, filter company + status
+ tanggal), `JournalService.postApproved` (`@Transactional`, `assertOpen`, idempoten), dan
`POST /api/v1/journals/post-approved` (APPROVER).

| # | Saran AI | Hint heuristik | Kategori | Keputusan | Alasan |
|---|---|---|---|---|---|
| 1 | Parameter user/period tidak divalidasi (baris 123) | – | HALUSINASI | TOLAK | Baris 123 tidak ada di diff (69 baris); user dari JWT, period di-bind `YearMonth` (salah format → 400) |
| 2 | Presisi uang tidak memadai | **VALID** | HALUSINASI | TOLAK | Method tidak menerima nominal; hint keliru karena kata kunci `BigDecimal` |
| 3 | Tidak ada batas transaksi | – | HALUSINASI | TOLAK | `@Transactional` ada; dibuktikan `BulkPostIT` & `BulkPostRollbackIT` |
| 4 | Query N+1 di `lockByStatusInRange` | **VALID** | HALUSINASI | TOLAK | Satu query; baris tidak dimuat; hint keliru karena kata kunci `N+1` |
| 5 | Jurnal bisa terambil dua kali | – | HALUSINASI | TOLAK | `PESSIMISTIC_WRITE` + status berubah ke POSTED |

**Evidence gate (nyata):**

- `./mvnw test` → **80 test, 0 gagal** (termasuk `BulkPostIT` 3 test dan `BulkPostRollbackIT` 1 test: gagal di tengah → kedua jurnal tetap APPROVED).
- `gitleaks v8.30.1` mode `dir` dan `git` (8 commit) → **no leaks found** (allowlist sempit: fixture palsu `RedactorTest`).
- DEVELOPER mencoba approve → `403`. Approve oleh `joko.lead` → `APPROVED`, `gateBlockers = []`.

## Pelajaran

1. **Model 3B: 5/5 saran halusinasi pada diff final** dan melewatkan 3 masalah serius pada diff pertama. Model lokal kecil
   cukup untuk komentar awal, bukan keputusan. Gunakan model kode ≥ 7B dan tetap HITL.
2. **Hint heuristik juga bisa salah** (kata kunci "BigDecimal"/"N+1" memberi hint VALID). Hint hanya alat bantu;
   kategori final selalu diisi manusia dengan alasan yang bisa diverifikasi.
3. Saran yang alasannya kabur bisa menunjuk masalah nyata (review #1 saran 2 → kebocoran multi-tenant). Klasifikasi
   berdasarkan **verifikasi**, bukan bunyi kalimat AI.
4. Saran valid sebaiknya diubah menjadi **test** (saran #7 review #2 → `BulkPostRollbackIT`).
