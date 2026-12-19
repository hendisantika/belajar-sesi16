#!/usr/bin/env bash
# =====================================================================
# Jalankan model di laptop/server sendiri: kode tidak keluar jaringan.
#
#   ./scripts/local-llm.sh            # pull semua model lab
#   ./scripts/local-llm.sh check      # cek API lokal & daftar model
#
# Pasang Ollama native (sekali):  curl -fsSL https://ollama.com/install.sh | sh
# Atau sebagai container di server internal tim:
#   docker run -d --name ollama -p 127.0.0.1:11434:11434 -v ollama:/root/.ollama ollama/ollama
# Catat lisensi tiap model sebelum dipakai (Qwen: Apache-2.0 / Qwen License, Llama: Llama Community License).
# =====================================================================
set -euo pipefail

OLLAMA_URL="${OLLAMA_BASE_URL:-http://localhost:11434}"

if [[ "${1:-}" == "check" ]]; then
  curl -fsS "$OLLAMA_URL/api/tags"
  echo
  exit 0
fi

# Jika ollama CLI tidak ada di host, pakai CLI di dalam container compose.
if command -v ollama >/dev/null 2>&1; then
  OLLAMA=(ollama)
else
  OLLAMA=(docker compose exec ollama ollama)
fi

"${OLLAMA[@]}" pull qwen2.5:7b          # teks umum: asisten SOP, agent closing, triase, narasi variance
"${OLLAMA[@]}" pull qwen2.5-coder:7b    # HITL code review
"${OLLAMA[@]}" pull llama3.2-vision     # use case 1: ekstraksi faktur
"${OLLAMA[@]}" pull nomic-embed-text    # use case 2: embedding RAG (768 dimensi)

# Uji cepat: model menjawab tanpa koneksi ke layanan AI pihak ketiga
"${OLLAMA[@]}" run qwen2.5-coder:7b "Jelaskan @Transactional di Spring dalam 3 kalimat"

# API lokal kompatibel untuk tools & IDE plugin
curl -fsS "$OLLAMA_URL/api/tags" >/dev/null && echo "Ollama API OK di $OLLAMA_URL"
