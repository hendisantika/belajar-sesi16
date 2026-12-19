# Kubernetes: accounting-ai-service + Ollama + PostgreSQL pgvector

```
                 Ingress (nginx) accounting-ai.local /api/v1
                               │  (SSE tanpa buffer, body 6 MB, timeout 300 dtk)
                               ▼
   ┌──────────── namespace accounting-ai (Pod Security: restricted) ─────────────┐
   │  Deployment accounting-ai-service (2 replika, HPA 2–4, PDB min 1)           │
   │     │ 5432                         │ 11434                                  │
   │     ▼                              ▼                                        │
   │  StatefulSet postgres          StatefulSet ollama ◄── Job ollama-pull-models│
   │  (pgvector, PVC 5Gi)           (PVC model 30Gi, opsi GPU)                   │
   └─────────────────────────────────────────────────────────────────────────────┘
   NetworkPolicy: default deny. Service hanya boleh keluar ke DNS, postgres, ollama.
   Ollama & PostgreSQL tidak punya Ingress dan hanya menerima koneksi dari service.
```

| File | Isi |
|---|---|
| `base/00-namespace.yaml` | Namespace + Pod Security Admission `restricted` |
| `base/postgres.yaml` | Secret lab, headless Service, StatefulSet pgvector (non-root UID 999) |
| `base/ollama.yaml` | Service, StatefulSet Ollama (non-root, read-only rootfs, PVC model, blok GPU opsional), Job pull model |
| `base/app-config.yaml` | ConfigMap (URL DB & Ollama, nama model, Swagger mati) |
| `base/app-deployment.yaml` | Deployment (init wait-for-postgres, probe, non-root UID 10001, read-only rootfs) |
| `base/app-service-ingress.yaml` | Service ClusterIP + Ingress `/api/v1` saja |
| `base/app-scaling.yaml` | HPA CPU + PodDisruptionBudget |
| `base/networkpolicy.yaml` | Default deny + allow minimal |
| `overlays/minikube/` | Laptop: `llama3.2:3b` + `nomic-embed-text`, 1 replika, resource kecil |

## Deploy di minikube

```bash
# 1. Cluster dengan CNI yang menegakkan NetworkPolicy
minikube start -p sesi16 --cni=calico --memory=6g --cpus=4 --addons=ingress,metrics-server

# 2. Image aplikasi ke node minikube
docker build -t accounting-ai-service:1.0 .
minikube -p sesi16 image load accounting-ai-service:1.0

# 3. Secret JWT (TIDAK di-commit)
kubectl create namespace accounting-ai --dry-run=client -o yaml | kubectl apply -f -
kubectl -n accounting-ai create secret generic accounting-ai-secret \
  --from-literal=APP_JWT_SECRET="$(openssl rand -base64 48)"

# 4. Semua resource (Job otomatis pull model ke PVC Ollama)
kubectl apply -k k8s/overlays/minikube        # server tim / produksi: kubectl apply -k k8s/base
kubectl -n accounting-ai wait --for=condition=complete job/ollama-pull-models --timeout=30m
kubectl -n accounting-ai rollout status deploy/accounting-ai-service

# 5. Akses
kubectl -n accounting-ai port-forward svc/accounting-ai-service 8086:80
curl -s -X POST localhost:8086/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"sari.approver","password":"Password123!"}'
# atau lewat Ingress: `minikube -p sesi16 tunnel`, lalu curl -H 'Host: accounting-ai.local' http://127.0.0.1/api/v1/...
```

Ganti model: ubah `OLLAMA_*_MODEL` di ConfigMap (atau overlay), jalankan ulang Job pull
(`kubectl -n accounting-ai delete job ollama-pull-models` lalu `apply -k` lagi), kemudian
`kubectl -n accounting-ai rollout restart deploy/accounting-ai-service`.

## Keputusan desain

- **Model di dalam cluster, tanpa Ingress**: hanya service yang bisa memanggil Ollama. Prompt dan data keuangan tidak
  keluar cluster.
- **Egress service dibatasi** ke DNS, PostgreSQL, dan Ollama. Jika ada kode yang mencoba mengirim data ke layanan AI
  publik, koneksinya diblok di tingkat jaringan.
- **Ollama boleh keluar ke HTTPS publik hanya untuk mengunduh model** (bukan jaringan internal). Untuk lingkungan
  air-gapped, hapus `ollama-egress-pull` dan isi PVC dari mirror internal.
- **`OLLAMA_PULL_STRATEGY=never`**: model disiapkan oleh Job (terkontrol & tercatat), bukan diunduh diam-diam oleh
  aplikasi saat start.
- **Aplikasi tidak menunggu Ollama**: kalau model belum siap, fitur AI menjawab 503 terkontrol, sedangkan fitur
  akuntansi tetap berjalan.
- **Semua Pod non-root** dengan `readOnlyRootFilesystem` (kecuali PostgreSQL yang menulis ke volume datanya),
  capability di-drop, dan token ServiceAccount tidak di-mount.
- **HPA hanya untuk service**: inferensi berjalan di Ollama. Untuk menambah kapasitas model, tambah node GPU/StatefulSet
  Ollama, bukan replika service. Rate limiter AI berjalan per instance, jadi kuota efektif per user adalah
  `APP_AI_RATE_PER_MINUTE × jumlah replika`.

## Batasan

- Secret PostgreSQL di `base/postgres.yaml` hanya untuk lab. Di produksi, gunakan External Secrets / Vault / Sealed Secrets.
- PostgreSQL masih satu replika tanpa backup otomatis. Di produksi, gunakan operator (CloudNativePG) atau managed database
  dengan backup PITR.
- Ollama berjalan sebagai satu replika dengan PVC RWO, sehingga tidak ada high availability untuk inferensi.

## Hasil verifikasi (19/12/2026, minikube v1.39.0, Kubernetes v1.37.0, profil `sesi16`, Calico)

| Cek | Hasil |
|---|---|
| `kubectl apply --dry-run=server` base & overlay minikube | 20/20 resource valid, **0 peringatan Pod Security `restricted`** |
| Deploy nyata overlay (PostgreSQL + service + Ingress + NetworkPolicy) | Pod `postgres-0` dan `accounting-ai-service` Running/Ready |
| Trial balance Nov 2026 lewat port-forward | 3.944.000.000 = 3.944.000.000, seimbang |
| Tanpa token / accountant approve | 401 / 403 |
| Fitur AI saat Ollama belum ada | 503 "Layanan AI lokal sedang tidak tersedia; proses akuntansi inti tetap bisa dilakukan manual" |
| Lewat Ingress (`Host: accounting-ai.local`) | login OK, `/api/v1/journals` tanpa token 401, `/actuator/health` 404 (tidak diekspos) |
| NetworkPolicy: service → `https://api.openai.com` | **diblok** (timeout) |
| NetworkPolicy: service → postgres | boleh |
| NetworkPolicy: pod dari namespace `default` → postgres | **diblok** |
| Pod Security: pod root tanpa securityContext | **ditolak** (`violates PodSecurity "restricted:latest"`) |
| PostgreSQL pgvector sebagai UID 999, capability di-drop (Docker) | `accepting connections`, `CREATE EXTENSION vector` 1.0.0 |
| Service sebagai UID 10001 + root FS read-only (Docker) | readiness UP, trial balance 200 |

Bug yang ditemukan saat deploy nyata dan sudah diperbaiki: init container `pg_isready` tanpa `-U` berhenti dengan
"no attempt" karena UID 10001 tidak ada di `/etc/passwd` image pgvector.

**Belum diverifikasi di cluster:** StatefulSet Ollama dan Job pull model. Image `ollama/ollama` (≈ 4 GB) ditambah model
tidak realistis diunduh dengan bandwidth saat verifikasi (≈ 0,7 MB/s). Manifest Ollama hanya lolos dry-run server dan Pod
Security; perilaku Ollama sebagai non-root dengan root FS read-only (`HOME=/tmp`, `OLLAMA_MODELS=/models`) perlu
dicek saat deploy pertama.
