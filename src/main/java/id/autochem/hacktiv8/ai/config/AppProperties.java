package id.autochem.hacktiv8.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 07.30
 */
/**
 * Konfigurasi aplikasi. Nilai rahasia (secret JWT) HANYA dari environment variable / Vault / Kubernetes Secret.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue Security security,
        @DefaultValue Ai ai) {

    /**
     * @param jwtSecret          secret HMAC (min 32 byte). Kosong -> acak saat start (dev saja)
     * @param issuer             klaim iss yang wajib cocok
     * @param audience           klaim aud yang wajib cocok
     * @param tokenTtl           umur access token, sengaja pendek
     * @param maxFailedAttempts  gagal login berturut-turut sebelum akun dikunci sementara
     * @param lockoutDuration    lama akun terkunci
     * @param corsAllowedOrigins origin frontend yang dipercaya, bukan "*"
     */
    public record Security(
            @DefaultValue("") String jwtSecret,
            @DefaultValue("accounting-ai-service") String issuer,
            @DefaultValue("accounting-api") String audience,
            @DefaultValue("15m") Duration tokenTtl,
            @DefaultValue("5") int maxFailedAttempts,
            @DefaultValue("15m") Duration lockoutDuration,
            @DefaultValue("http://localhost:3000") List<String> corsAllowedOrigins) {
    }

    /**
     * Guardrail &amp; pilihan model AI.
     *
     * @param maxPromptChars       batas panjang input user ke LLM (OWASP LLM10 Unbounded Consumption)
     * @param requestsPerMinute    rate limit panggilan AI per user per menit
     * @param reviewModel          model kode untuk HITL code review (lokal)
     * @param visionModel          model vision untuk ekstraksi faktur (lokal)
     * @param triageMinConfidence  di bawah ini tiket dirutekan ke triase manual
     * @param varianceThresholdPct akun dengan |variance %| >= nilai ini masuk narasi
     * @param agentMaxToolCalls    batas jumlah panggilan tool per sesi agent (biaya &amp; langkah dibatasi)
     * @param ragTopK              jumlah potongan dokumen yang diambil per pertanyaan
     * @param ragSimilarityThreshold kemiripan minimum potongan dokumen agar dipakai sebagai konteks
     * @param chatMemoryRetention  masa simpan riwayat percakapan asisten SOP
     */
    public record Ai(
            @DefaultValue("8000") int maxPromptChars,
            @DefaultValue("20") int requestsPerMinute,
            @DefaultValue("qwen2.5-coder:7b") String reviewModel,
            @DefaultValue("llama3.2-vision") String visionModel,
            @DefaultValue("0.7") double triageMinConfidence,
            @DefaultValue("10") int varianceThresholdPct,
            @DefaultValue("8") int agentMaxToolCalls,
            @DefaultValue("4") int ragTopK,
            @DefaultValue("0.6") double ragSimilarityThreshold,
            @DefaultValue("30d") Duration chatMemoryRetention) {
    }
}
