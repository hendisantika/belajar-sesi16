package id.autochem.hacktiv8.ai.ticket;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.54
 */
/**
 * Simulasi JSM untuk lab: tiket disimpan di tabel service_ticket. Di lingkungan nyata diganti implementasi
 * REST ke Jira Service Management (POST /rest/servicedeskapi/request) dengan token dari Vault.
 */
@Component
@RequiredArgsConstructor
public class LocalJsmClient implements JsmClient {

    private final JdbcClient jdbc;

    @Override
    public String create(Long companyId, String createdBy, IncomingEmail mail, String requestType, Priority priority,
                         TicketTriage ai) {
        long next = jdbc.sql("SELECT COALESCE(MAX(id), 0) + 1 FROM service_ticket").query(Long.class).single();
        String key = "FIN-" + next;
        jdbc.sql("""
                        INSERT INTO service_ticket (company_id, ticket_key, sender, subject, body_redacted, request_type,
                            priority, ai_category, ai_priority, ai_summary, ai_confidence, created_by)
                        VALUES (:c, :k, :s, :subj, :body, :rt, :p, :aic, :aip, :ais, :aiconf, :by)""")
                .param("c", companyId).param("k", key).param("s", mail.from()).param("subj", mail.subject())
                .param("body", mail.body()).param("rt", requestType)
                .param("p", priority == null ? null : priority.name())
                .param("aic", ai == null || ai.category() == null ? null : ai.category().name())
                .param("aip", ai == null || ai.priority() == null ? null : ai.priority().name())
                .param("ais", ai == null ? null : truncate(ai.summary()))
                .param("aiconf", ai == null ? null : BigDecimal.valueOf(Math.max(0, Math.min(1, ai.confidence())))
                        .setScale(3, RoundingMode.HALF_UP))
                .param("by", createdBy)
                .update();
        return key;
    }

    private static String truncate(String s) {
        return s == null || s.length() <= 500 ? s : s.substring(0, 500);
    }
}
