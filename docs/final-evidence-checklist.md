# Final Evidence Checklist (lintas modul)

Deliverable Sesi 16. Status: ✅ ada & terverifikasi di repo ini · 🔗 dari repo sesi sebelumnya · ⚠️ belum ada / prototype.

| Area | Status | Bukti |
|---|---|---|
| Test report (unit, integration, API) hijau | ✅ | `./mvnw test` → 80 test, 0 gagal (19/12/2026). CI mengunggah `target/surefire-reports` (`.github/workflows/ci.yml`) |
| Alur accounting end-to-end | ✅ | `CapstoneFlowIT`: Login → COA → Journal → Approve → Posting idempoten → GL → Trial Balance |
| Penolakan business rule / 403 / failure terkontrol | ✅ | `CapstoneFlowIT` (jurnal tidak seimbang 422, periode terkunci 422, approver membuat jurnal 403, mass assignment status ditolak, jurnal company lain tidak terlihat), `GuardrailIT` (prompt terlalu panjang 413, Ollama mati → 503 terkontrol) |
| Error handling & error contract konsisten | ✅ | `ApiExceptionHandler`: `ProblemDetail` (RFC 9457) 400/401/403/404/409/413/422/429/500/503 + `errorId` |
| Security: JWT/RBAC, bukti 401/403 | ✅ | `SecurityConfig`, `@PreAuthorize` di setiap endpoint, `AuthIT` (tanpa token 401, password salah 401 dengan pesan seragam), test 403 di tiap IT |
| Security: findings register | 🔗 | `belajar-sesi14/docs/findings-register.md`, `threat-model.md` |
| Secret scan | ✅ | gitleaks `dir` + `git` → no leaks found; job `secret-scan` di CI |
| Deployment: Docker/Compose | ✅ | `Dockerfile` (multi-stage, non-root, build lokal berhasil), `compose.yaml` (pgvector + Ollama, bind 127.0.0.1) |
| Deployment: pipeline | ✅ | `.github/workflows/ci.yml` (build-test, gitleaks, Trivy image) |
| Deployment: K8s manifest | ✅ / ⚠️ | [`k8s/`](../k8s/README.md): base + overlay minikube (service, PostgreSQL pgvector, Ollama, Job pull model, Ingress, HPA, PDB, NetworkPolicy, Pod Security restricted). Di-deploy nyata di minikube + Calico: service, PostgreSQL, Ingress & NetworkPolicy terverifikasi; Ollama baru lolos dry-run server |
| Gateway terproteksi | 🔗 | Spring Cloud Gateway di `belajar-sesi12/gateway`. Repo ini memvalidasi JWT langsung (resource server) |
| Operasi: backup-restore log & runbook | ⚠️ | Belum ada di repo ini. Rujukan runbook incident response Sesi 15 (di luar repo) |
| Observability: health, metrics | ✅ | `/actuator/health` (liveness/readiness), `/actuator/metrics` termasuk `gen_ai.client.*` (token & latency Spring AI) |
| Observability: log correlation | ✅ | `errorId` di ProblemDetail & log; logger `SECURITY_AUDIT` dan `AI_AUDIT`; tabel `ai_audit_log` |
| AI review: checklist | ✅ | [`secure-ai-review-checklist.md`](secure-ai-review-checklist.md), `.github/pull_request_template.md` |
| AI review: change-review evidence | ✅ | [`change-review-evidence.md`](change-review-evidence.md) — 3 review nyata dengan Ollama lokal, respons di `docs/evidence/` |
| Usulan AI melalui human review & testing | ✅ | Review #3 APPROVED setelah 5 saran diklasifikasi, 80 test hijau, gitleaks bersih |
| Use case Spring AI (checklist slide) | ✅ | UC1 `UseCaseIT` (faktur → DRAFT), UC2 `RagIT` (sumber + filter company), UC3 triase + evaluasi, UC4 angka SQL + `NumberVerifier` |
| Set evaluasi per use case | ✅ / ⚠️ | UC3: `eval/ticket-triage-eval.json` (10 tiket; produksi 50–100). UC1/UC2/UC4: skenario di IT, belum set berlabel terpisah |
| Dokumentasi: arsitektur, API, batasan prototype | ✅ | [`technical-report.md`](technical-report.md), `README.md`, Swagger `/swagger-ui.html` |
| Artefak di-commit ke repository capstone | ✅ | Commit `#1`–`#8` di `hendisantika/belajar-sesi16` |
