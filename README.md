# belajar-sesi16 — Local LLMs, HITL & Secure AI Co-Development Review

Implementasi kode **Sesi 16** (Enterprise Java & Spring Boot Engineering, Modul 04): capstone sistem akuntansi
`accounting-ai-service` + fitur AI dengan **model lokal (Ollama) via Spring AI**, **human-in-the-loop review**, dan
**guardrails**.

| Komponen | Versi |
|---|---|
| Java / Spring Boot / Spring AI | 25 / 4.2.1 / 2.1.1 |
| Database | PostgreSQL 19 + pgvector (Flyway V1–V9) |
| Model (default) | `qwen2.5:7b` (chat), `qwen2.5-coder:7b` (review), `llama3.2-vision` (faktur), `nomic-embed-text` (embedding) |

## Menjalankan

```bash
cp .env.example .env                        # isi APP_JWT_SECRET (openssl rand -base64 48)
docker compose --profile ollama up -d       # PostgreSQL pgvector + Ollama (semua bind 127.0.0.1)
./scripts/local-llm.sh                      # pull model sekali
set -a; source .env; set +a; ./mvnw spring-boot:run
```

- Ollama sudah terpasang native? `docker compose up -d postgres` saja.
- Port 5432 terpakai? `DB_HOST_PORT=25432 docker compose up -d postgres` lalu
  `DB_URL=jdbc:postgresql://localhost:25432/accounting_ai`.
- Laptop kecil: model bisa diganti lewat env, mis. `OLLAMA_CHAT_MODEL=llama3.2:3b OLLAMA_REVIEW_MODEL=llama3.2:3b`.
- Swagger: http://localhost:8086/swagger-ui.html · Health: `/actuator/health` · Metrik AI: `/actuator/metrics/gen_ai.client.operation`

Test (tidak butuh Ollama; model di-stub, DB via Testcontainers):

```bash
./mvnw test        # 80 test
```

Image: `docker build -t accounting-ai-service:1.0 .` · Kubernetes (service + Ollama + pgvector): lihat [`k8s/README.md`](k8s/README.md)

## User lab (password `Password123!`)

| Username | Role | Company |
|---|---|---|
| `andi.accountant` | ACCOUNTANT | 1 (ACI) |
| `sari.approver` | APPROVER | 1 |
| `rina.controller` | CONTROLLER | 1 |
| `budi.auditor` | AUDITOR | 1 |
| `admin.aci` | ADMIN | 1 |
| `dewi.dev` | DEVELOPER | 1 |
| `joko.lead` | TECH_LEAD, DEVELOPER | 1 |
| `tono.accountant` | ACCOUNTANT | 2 (ACT) |

```bash
TOKEN=$(curl -s -X POST localhost:8086/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"sari.approver","password":"Password123!"}' | jq -r .accessToken)
```

## Peta materi slide → kode

| Materi | Kode | Endpoint |
|---|---|---|
| Capstone COA → Journal → Posting → GL → TB | `account`, `period`, `journal`, `ledger` | `/api/v1/accounts`, `/api/v1/journals/**`, `/api/v1/ledger/{code}`, `/api/v1/reports/trial-balance` |
| Integrasi model lokal (Spring AI + Ollama) | `application.yml`, `compose.yaml`, `scripts/local-llm.sh` | – |
| Guardrails (redaksi, pemisahan instruksi/data, output filter, rate limit, audit) | `guardrail/*` | `POST /api/v1/ai/ask`, `GET /api/v1/ai/audit` |
| HITL code review (VALID / BERISIKO / HALUSINASI, approval gate, PR template) | `review/*`, `.github/pull_request_template.md` | `/api/v1/reviews/**` |
| RAG asisten SOP (pgvector, filter company, sumber, memori chat, streaming) | `rag/*`, `docs/knowledge/` | `/api/v1/knowledge/documents`, `/api/v1/assistant/chat` (SSE), `/ask` |
| AI Agent (tool read-only, batas langkah, verifikasi) | `agent/*` | `POST /api/v1/agents/closing-review?period=2026-11` |
| UC1 Ekstraksi faktur → jurnal DRAFT | `invoice/*` | `POST /api/v1/invoices/intake` (multipart `scan`) |
| UC3 Klasifikasi & routing tiket | `ticket/*`, `eval/ticket-triage-eval.json` | `/api/v1/tickets/triage`, `/evaluate` |
| UC4 Narasi variance | `variance/*` | `/api/v1/reports/variance`, `/narratives`, `/narratives/{id}/approve` |

## Deliverable Sesi 16

- [Secure AI review checklist & workflow](docs/secure-ai-review-checklist.md)
- [Change-review evidence](docs/change-review-evidence.md) — review nyata dengan Ollama lokal, respons di `docs/evidence/`
- [Final evidence checklist](docs/final-evidence-checklist.md)
- [Final technical report](docs/technical-report.md) — arsitektur, hasil evaluasi, batasan prototype

## Demo capstone (10–15 menit)

1. Login → `GET /api/v1/auth/me`
2. COA: `POST /api/v1/accounts` → Journal multi-baris `POST /api/v1/journals`
3. Approve (`sari.approver`) → Posting dengan `Idempotency-Key` dua kali → tetap satu posting
4. GL `GET /api/v1/ledger/6501?from=2026-12-01&to=2026-12-31` → Trial balance seimbang
5. Tunjukkan: jurnal tidak seimbang ditolak (422), approver membuat jurnal (403), Ollama mati → 503 terkontrol
6. AI: agent closing November (cek deterministik menemukan JV-2026-11-0005 tidak seimbang), narasi variance dengan
   angka karangan yang ditandai, alur review HITL sampai approval gate
7. Sebutkan batasan prototype ([technical report §6](docs/technical-report.md#6-batasan-prototype-belum-siap-produksi))
