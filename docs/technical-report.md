# Final Technical Report — accounting-ai-service

Deliverable Sesi 16 (bagian 3/3): Local LLMs, HITL & Secure AI Co-Development Review.

## 1. Ringkasan

`accounting-ai-service` adalah capstone sistem akuntansi (COA → Journal → Approve → Posting → GL → Trial Balance) yang
ditambah fitur AI memakai **model lokal (Ollama) lewat Spring AI**. Prinsip desain: AI membuat **draft**, perhitungan
dan validasi bersifat **deterministik** di Java/SQL, dan keputusan yang mengubah data keuangan tetap di tangan
**manusia** (HITL). Semua panggilan AI melalui satu lapisan guardrail yang mencatat audit.

## 2. Arsitektur

```
Client ──JWT──► Spring Boot 4.2 (Java 25, port 8086)
                 ├─ security     JWT HS256, RBAC @PreAuthorize, company_id dari token, lockout login
                 ├─ ledger       account, period, journal (idempoten, SoD, lock), GL, trial balance
                 ├─ guardrail    Redactor → batas prompt → rate limit → [model] → OutputFilter → ai_audit_log
                 ├─ review       CodeReviewAssistant + klasifikasi manusia + approval gate
                 ├─ rag          Tika + TokenTextSplitter → pgvector (filter company_id) + ChatMemory JDBC + SSE
                 ├─ agent        ClosingAssistant + LedgerTools (read-only, budget tool call) + cek deterministik
                 ├─ invoice      vision → InvoiceData → validasi Java → jurnal DRAFT
                 ├─ ticket       few-shot enum → JSM (simulasi) / TRIAGE_MANUAL + evaluator
                 └─ variance     SQL budget vs actual → narasi → NumberVerifier → approval controller
                         │                         │
                PostgreSQL 19 + pgvector    Ollama (lokal/server tim)
                (Flyway V1–V9)              qwen2.5:7b · qwen2.5-coder:7b · llama3.2-vision · nomic-embed-text
```

## 3. Fitur AI dan kontrolnya

| Fitur | Pola | Kontrol utama | Endpoint |
|---|---|---|---|
| Asisten AI developer | Prompt + guardrail | Redaksi, `<data>`, OutputFilter, audit | `POST /api/v1/ai/ask` |
| HITL code review | LLM + klasifikasi manusia | Gate: saran terklasifikasi, test & security terbukti, no self-approve | `/api/v1/reviews/**` |
| UC2 Asisten SOP | RAG + memori + streaming | Filter `company_id`, sumber wajib, "tidak ditemukan" tanpa memanggil model, screening injection, retensi memori 30 hari | `/api/v1/assistant/**`, `/api/v1/knowledge/**` |
| Agent closing | Tool calling | Tool read-only, company dari token, maks 8 panggilan tool, flag `AI_CONTRADICTS_DATA` / `NO_TOOL_EVIDENCE` | `POST /api/v1/agents/closing-review` |
| UC1 Faktur → jurnal | Vision + structured output | Magic bytes PNG/JPEG, DPP+PPN=total, PPN 11%, vendor terdaftar, rangkap (nomor & SHA-256), selalu DRAFT, file asli disimpan | `POST /api/v1/invoices/intake` |
| UC3 Triase tiket | Few-shot + enum | temperature 0, confidence < 0.7 / LAINNYA / output rusak → `TRIAGE_MANUAL`, body teredaksi | `/api/v1/tickets/**` |
| UC4 Narasi variance | Template + data JSON | Angka dari SQL, top 5 ≥ 10%, angka teks ⊂ data, approval controller menolak angka di luar data | `/api/v1/reports/variance/**` |

## 4. Hasil pengujian

**Otomatis (CI, model di-stub):** 80 test, 0 gagal — unit (Redactor, OutputFilter, heuristik, NumberVerifier,
domain Journal) dan integration dengan Testcontainers pgvector (Auth, Capstone, Guardrail, CodeReview, RAG, Agent,
UseCase, BulkPost, rollback).

**Evidence run dengan model lokal nyata** (`llama3.2:3b`, laptop tanpa GPU khusus, 19/12/2026):

| Skenario | Hasil | Latency |
|---|---|---|
| Code review diff `postAll` | 5 saran; 3 valid, 1 berisiko, 1 halusinasi; melewatkan `double`, `@Transactional`, periode | 4,7 s |
| Code review diff final | 5/5 halusinasi (termasuk rujukan baris yang tidak ada) | 3,3 s |
| Evaluasi triase (10 tiket) | Akurasi kategori **0,9**, prioritas **0,8**; 1 output rusak → jalur manual | 6,6 s total |
| Agent closing Nov 2026 | AI memanggil 1 tool, temuan lemah ("No data available"); cek deterministik: 1 draft tidak seimbang, `readyToClose=false` | 1,3 s |
| Narasi variance Nov 2026 | Model **mengarang 3 angka** (Rp 784 jt vs data Rp 78,4 jt; 200 jt vs 20 jt; 110 jt vs 11 jt) → semua ditandai `NumberVerifier` | 1,8 s |

Respons lengkap: `docs/evidence/`. Kesimpulan: kontrol deterministik (cek angka, cek data agent, approval gate) adalah
yang membuat fitur aman dipakai; model kecil saja tidak dapat dipercaya.

## 5. Keputusan desain

- **Model lokal** untuk kode & data keuangan: data tidak keluar jaringan, biaya dapat diprediksi; trade-off: kualitas
  lebih rendah dari model besar → diimbangi HITL dan validasi deterministik.
- **Satu pintu guardrail (`AiGuard`)** untuk semua fitur: redaksi, batas, rate limit, audit konsisten.
- **Structured output → record + validasi Java**, bukan percaya JSON model.
- **Audit `REQUIRES_NEW`**: log tetap tercatat walau transaksi bisnis rollback.
- **Agent tanpa parameter company**: model tidak bisa meminta data company lain (anti excessive agency/BOLA).

## 6. Batasan (prototype, belum siap produksi)

- Login & JWT HS256 internal untuk lab; produksi memakai IdP (OIDC) dan Spring Cloud Gateway (Sesi 12).
- `LocalJsmClient` menyimpan tiket ke tabel; integrasi REST Jira Service Management belum dibuat.
- Set evaluasi kecil (10 tiket); produksi butuh 50–100 contoh nyata per use case dan pelacakan per versi model/prompt.
- RAG & vision belum diuji dengan model nyata (`nomic-embed-text`, `llama3.2-vision` tidak terpasang di mesin evidence).
- Rate limiter in-memory (per instance); multi-instance butuh Redis/Bucket4j terdistribusi.
- Manifest K8s (`k8s/`) sudah ada dan service + PostgreSQL + NetworkPolicy terverifikasi di minikube; StatefulSet Ollama
  belum dijalankan di cluster (hanya dry-run). Runbook backup-restore dan SAST/SCA penuh (ada di Sesi 14) belum
  dipasang di repo ini.
- Hint heuristik review berbasis kata kunci dan terbukti bisa keliru; hanya alat bantu.
