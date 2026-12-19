package id.autochem.hacktiv8.ai.guardrail;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.24
 */
/**
 * Audit trail panggilan AI: siapa, fitur apa, model apa, prompt &amp; respons (SUDAH diredaksi, dipotong),
 * jumlah redaksi, flag guardrail, dan latency. Ditulis di transaksi terpisah agar tetap tercatat walau
 * proses bisnis di sekitarnya gagal.
 */
@Service
@RequiredArgsConstructor
public class AiAuditService {

    private static final Logger LOG = LoggerFactory.getLogger("AI_AUDIT");
    private static final int MAX_STORED = 4_000;

    private final JdbcClient jdbc;
    private final Redactor redactor;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Entry e) {
        // redaksi sekali lagi (defense in depth): log tidak boleh berisi secret meskipun pemanggil lupa
        Redactor.Result prompt = redactor.scan(truncate(e.prompt()));
        String response = redactor.redact(truncate(e.response()));
        String flags = e.flags() == null || e.flags().isEmpty() ? null : String.join(",", e.flags());
        jdbc.sql("""
                        INSERT INTO ai_audit_log (company_id, username, feature, model, prompt_redacted,
                                                  response_redacted, redaction_count, flags, outcome, latency_ms)
                        VALUES (:companyId, :username, :feature, :model, :prompt, :response, :redactions,
                                :flags, :outcome, :latency)""")
                .param("companyId", e.companyId()).param("username", e.username()).param("feature", e.feature())
                .param("model", e.model()).param("prompt", prompt.text()).param("response", response)
                .param("redactions", e.redactions() + prompt.redactions()).param("flags", flags)
                .param("outcome", e.outcome().name()).param("latency", e.latencyMs())
                .update();
        LOG.info("AI_CALL user={} company={} feature={} model={} outcome={} redactions={} flags={} latencyMs={}",
                e.username(), e.companyId(), e.feature(), e.model(), e.outcome(), e.redactions(), flags,
                e.latencyMs());
    }

    @Transactional(readOnly = true)
    public List<AuditRow> recent(Long companyId, int limit) {
        return jdbc.sql("""
                        SELECT id, username, feature, model, prompt_redacted, response_redacted, redaction_count,
                               flags, outcome, latency_ms, created_at
                        FROM ai_audit_log WHERE company_id = :companyId ORDER BY id DESC LIMIT :limit""")
                .param("companyId", companyId).param("limit", Math.min(Math.max(limit, 1), 200))
                .query(AuditRow.class).list();
    }

    private static String truncate(String s) {
        return s == null || s.length() <= MAX_STORED ? s : s.substring(0, MAX_STORED) + "...[dipotong]";
    }

    public enum Outcome {
        SUCCESS, BLOCKED, FLAGGED, ERROR
    }

    public record Entry(Long companyId, String username, String feature, String model, String prompt,
                        String response, int redactions, List<String> flags, Outcome outcome, Long latencyMs) {
    }

    public record AuditRow(Long id, String username, String feature, String model, String promptRedacted,
                           String responseRedacted, int redactionCount, String flags, String outcome,
                           Long latencyMs, Instant createdAt) {
    }
}
