package id.autochem.hacktiv8.ai.variance;

import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import id.autochem.hacktiv8.ai.common.ResourceNotFoundException;
import id.autochem.hacktiv8.ai.config.AppProperties;
import id.autochem.hacktiv8.ai.guardrail.AiGuard;
import id.autochem.hacktiv8.ai.guardrail.OutputFilter;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 12.08
 */
/**
 * Use Case 4: query data -> hitung di Java -> prompt template + data JSON -> draft narasi -> cek angka
 * -> review &amp; persetujuan controller. Narasi = draft; tanggung jawab tetap pada controller keuangan.
 */
@Service
public class VarianceNarrativeService {

    static final String SYSTEM = """
            Tulis komentar variance untuk manajemen dalam Bahasa Indonesia.
            Gunakan HANYA angka dari data; jangan menghitung atau menambah angka.
            Satu paragraf per akun; penyebab ditulis sebagai dugaan.""";

    private final ReportRepository reports;
    private final ChatClient.Builder chat;
    private final JsonMapper json;
    private final NumberVerifier verifier;
    private final AiGuard guard;
    private final JdbcClient jdbc;
    private final Clock clock;
    private final BigDecimal threshold;
    private final String model;

    public VarianceNarrativeService(ReportRepository reports, ChatClient.Builder chat, JsonMapper json,
                                    NumberVerifier verifier, AiGuard guard, JdbcClient jdbc, Clock clock,
                                    AppProperties properties,
                                    @Value("${spring.ai.ollama.chat.model:unknown}") String model) {
        this.reports = reports;
        this.chat = chat;
        this.json = json;
        this.verifier = verifier;
        this.guard = guard;
        this.jdbc = jdbc;
        this.clock = clock;
        this.threshold = BigDecimal.valueOf(properties.ai().varianceThresholdPct());
        this.model = model;
    }

    /** 1. Angka dihitung Java/SQL, BUKAN oleh LLM: |variance %| >= ambang, top 5 berdasarkan selisih. */
    public List<VarianceLine> topVariances(Long companyId, YearMonth period) {
        return reports.budgetVsActual(companyId, period).stream()
                .filter(v -> v.variancePct().abs().compareTo(threshold) >= 0)
                .sorted(Comparator.comparing((VarianceLine v) -> v.variance().abs()).reversed())
                .limit(5).toList();
    }

    public NarrativeResponse draft(CurrentUser user, YearMonth period) {
        List<VarianceLine> top = topVariances(user.companyId(), period);
        if (top.isEmpty()) {
            throw new BusinessRuleException("Tidak ada akun dengan variance >= " + threshold + "% pada " + period);
        }
        String data = json.writeValueAsString(top);
        AiGuard.Prepared p = guard.prepare(user, "VARIANCE_NARRATIVE", "Periode " + period + ". Data: " + data);
        String text;
        try {
            // 2. LLM hanya menulis narasi dari angka yang diberikan
            String raw = chat.build().prompt()
                    .system(SYSTEM)
                    .user(u -> u.text("Periode {p}. Data variance (JSON): {data}")
                            .param("p", period.toString())
                            .param("data", data))
                    .call().content();
            OutputFilter.Inspection out = guard.complete(p, model, raw);
            text = out.text();
        } catch (RuntimeException ex) {
            guard.failed(p, model, ex);
            throw ex;
        }
        // 3. cek angka di teks ⊂ data, lalu simpan sebagai DRAFT untuk controller
        List<String> unverified = verifier.unverified(text, top, period);
        Long id = jdbc.sql("""
                        INSERT INTO variance_narrative (company_id, period, data_json, draft_text, unverified_numbers,
                                                        model, created_by)
                        VALUES (:c, :p, :d, :t, :u, :m, :by) RETURNING id""")
                .param("c", user.companyId()).param("p", period.toString()).param("d", data).param("t", text)
                .param("u", unverified.isEmpty() ? null : String.join(" | ", unverified))
                .param("m", model).param("by", user.username())
                .query(Long.class).single();
        return get(user, id);
    }

    /** Controller mengedit &amp; menyetujui. Teks final juga dicek angkanya; angka di luar data ditolak. */
    @Transactional
    public NarrativeResponse approve(CurrentUser user, Long id, String finalText) {
        NarrativeResponse current = get(user, id);
        if (!"DRAFT".equals(current.status())) {
            throw new BusinessRuleException("Narasi sudah disetujui");
        }
        List<VarianceLine> data = List.of(json.readValue(current.dataJson(), VarianceLine[].class));
        List<String> unverified = verifier.unverified(finalText, data, YearMonth.parse(current.period()));
        if (!unverified.isEmpty()) {
            throw new BusinessRuleException("Teks final berisi angka yang tidak ada di data: " + unverified);
        }
        jdbc.sql("""
                        UPDATE variance_narrative SET final_text = :t, status = 'APPROVED', approved_by = :by,
                               approved_at = :at WHERE id = :id AND company_id = :c""")
                .param("t", finalText).param("by", user.username()).param("at", java.sql.Timestamp.from(clock.instant()))
                .param("id", id).param("c", user.companyId()).update();
        return get(user, id);
    }

    public NarrativeResponse get(CurrentUser user, Long id) {
        return jdbc.sql("""
                        SELECT id, period, data_json, draft_text, unverified_numbers, final_text, status, model,
                               created_by, approved_by, approved_at
                        FROM variance_narrative WHERE id = :id AND company_id = :c""")
                .param("id", id).param("c", user.companyId())
                .query((rs, n) -> new NarrativeResponse(rs.getLong("id"), rs.getString("period"),
                        rs.getString("data_json"), rs.getString("draft_text"),
                        rs.getString("unverified_numbers") == null ? List.of()
                                : List.of(rs.getString("unverified_numbers").split(" \\| ")),
                        rs.getString("final_text"), rs.getString("status"), rs.getString("model"),
                        rs.getString("created_by"), rs.getString("approved_by"),
                        rs.getTimestamp("approved_at") == null ? null : rs.getTimestamp("approved_at").toInstant()))
                .optional().orElseThrow(() -> new ResourceNotFoundException("Narasi tidak ditemukan"));
    }

    public record NarrativeResponse(Long id, String period, String dataJson, String draftText,
                                    List<String> unverifiedNumbers, String finalText, String status, String model,
                                    String createdBy, String approvedBy, Instant approvedAt) {
    }
}
