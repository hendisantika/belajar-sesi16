# Secure AI Review Checklist & Workflow

Deliverable Sesi 16 (bagian 1/3). Berlaku untuk **dua** hal: (a) kode yang ditulis/direview dengan bantuan AI, dan
(b) fitur AI di dalam aplikasi (`accounting-ai-service`).

## 1. Workflow AI review (HITL)

```
Developer + AI lokal ──► Self-review ──► POST /api/v1/reviews ──► AiGuard (redaksi, batas, rate limit, audit)
                                              │
                                              ▼
                               CodeReviewAssistant (Ollama, temperature 0.2, <diff> = data)
                                              │  saran + hint heuristik (bukan keputusan)
                                              ▼
 TECH_LEAD klasifikasi tiap saran: VALID / BERISIKO / HALUSINASI + keputusan TERIMA / UBAH / TOLAK + alasan
                                              │
                                              ▼
           Evidence: test hijau + security scan lulus ──► Approval gate ──► Merge (branch protection, CI hijau)
```

| Tahap | Kontrol | Implementasi |
|---|---|---|
| Sanitasi input | Redaksi secret, password, NPWP, JWT, bearer, AWS key, private key, kredensial di URL | `guardrail/Redactor`, unit test `RedactorTest` |
| Scope prompt | Batas 8.000 karakter; instruksi sistem terpisah dari data (`<diff>`, `<data>`, `<email>`); tag penutup di data dinetralkan | `AiGuard.prepare`, `GuardedAssistant`, `CodeReviewAssistant` |
| Model | Lokal (Ollama) — kode & data keuangan tidak keluar jaringan; port hanya `127.0.0.1` | `compose.yaml`, `application.yml` |
| Output | Output = input tak tepercaya: deteksi secret, HTML aktif, SQL destruktif, `rm -rf`, `curl \| sh`, mematikan security; tidak pernah dieksekusi | `guardrail/OutputFilter` |
| Kuota | Rate limit per user/menit (429 + `Retry-After`) | `AiRateLimiter` |
| Audit | Prompt & respons **setelah redaksi**, model, latency, flag, outcome — transaksi terpisah (`REQUIRES_NEW`) | `AiAuditService`, tabel `ai_audit_log`, `GET /api/v1/ai/audit` |
| Klasifikasi manusia | HALUSINASI hanya boleh TOLAK; non-VALID tidak boleh TERIMA; alasan wajib | `AiSuggestion.classify` |
| Approval gate | Tidak boleh approve sendiri; semua saran terklasifikasi; test & security terbukti | `CodeChangeReview.gateBlockers` |
| Merge | Template PR menandai bagian AI; CI wajib hijau; ≥ 1 approval manusia; **tanpa auto-merge dari AI** | `.github/pull_request_template.md`, `.github/workflows/ci.yml` |

## 2. Checklist developer (sebelum minta review)

- [ ] Model yang dipakai lokal / disetujui perusahaan (bukan layanan AI publik untuk kode & data rahasia)
- [ ] Tidak ada secret, data produksi, atau data pribadi di prompt (cek hasil redaksi di audit log)
- [ ] Saya memahami dan bisa menjelaskan **setiap baris** kode dari AI
- [ ] Bagian berbantuan AI ditandai di PR (`aiAssistedParts`)
- [ ] Test unit/integration untuk logika bisnis yang ditulis AI sudah ada dan hijau
- [ ] Tidak ada method/API/dependency yang "dikarang" (sudah dicek ke codebase & dokumentasi)

## 3. Checklist reviewer (manusia) — fokus risiko sistem akuntansi

- [ ] Uang memakai `BigDecimal` (bukan `double`/`float`)
- [ ] Batas transaksi (`@Transactional`) & locking benar; operasi massal all-or-nothing
- [ ] Posting idempoten (tidak ada posting ganda saat retry)
- [ ] Periode terkunci dihormati (`PeriodService.assertOpen`)
- [ ] Multi-tenant: semua query difilter `company_id` dari token (anti-BOLA)
- [ ] Otorisasi `@PreAuthorize` dan segregation of duties (pembuat ≠ approver)
- [ ] Tidak ada N+1 / query tanpa index
- [ ] Tidak ada secret hard-coded; log tidak membocorkan data sensitif
- [ ] Setiap saran AI diklasifikasi dengan alasan yang bisa diverifikasi (test, inspeksi kode, dokumentasi)

## 4. Checklist fitur AI di aplikasi

- [ ] Angka keuangan dihitung SQL/Java, bukan LLM; angka di teks AI diverifikasi ⊂ data (`NumberVerifier`)
- [ ] Hasil AI yang menyentuh data keuangan selalu **DRAFT** (faktur → jurnal DRAFT, narasi → DRAFT, agent → laporan)
- [ ] Agent hanya punya tool **read-only**, company dari token (bukan parameter tool), batas jumlah panggilan tool
- [ ] RAG difilter `company_id`, dokumen discreening (prompt injection), jawaban menyebut sumber, tidak ditemukan → bilang tidak tahu
- [ ] Klasifikasi ragu (confidence rendah / LAINNYA / output rusak) → antrian manual
- [ ] Set evaluasi berlabel dijalankan ulang setiap ganti model/prompt
- [ ] Metrik token & latency terlihat di Actuator (`gen_ai.client.*`)

## 5. Pemetaan OWASP Top 10 untuk Aplikasi LLM

| Risiko | Mitigasi di repo ini |
|---|---|
| LLM01 Prompt Injection | Pemisahan instruksi/data, netralisasi tag, `KnowledgeScreener` menolak dokumen RAG berisi instruksi, aksi terbatas |
| LLM02 Sensitive Info Disclosure | `Redactor` sebelum prompt & sebelum log; model lokal |
| LLM03 Supply Chain | Model dari registry Ollama resmi, versi image di-pin, action CI di-pin SHA, Trivy |
| LLM04 Data & Model Poisoning | Upload knowledge hanya ADMIN, screening, metadata sumber, versi lama diganti |
| LLM05 Improper Output Handling | `OutputFilter`, structured output → record, validasi deterministik, output tidak dieksekusi |
| LLM06 Excessive Agency | `LedgerTools` read-only, budget tool call, approve/posting tetap manusia |
| LLM07 System Prompt Leakage | Tidak ada secret di system prompt |
| LLM08 Vector & Embedding Weaknesses | Filter `company_id` di retrieval |
| LLM09 Misinformation | Sumber wajib, `NumberVerifier`, cek deterministik agent, HITL |
| LLM10 Unbounded Consumption | Rate limit, batas panjang prompt, retry maks 2, budget tool call |
