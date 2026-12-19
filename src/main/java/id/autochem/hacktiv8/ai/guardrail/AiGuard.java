package id.autochem.hacktiv8.ai.guardrail;

import id.autochem.hacktiv8.ai.config.AppProperties;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.30
 */
/**
 * Satu pintu guardrail untuk SEMUA fitur AI:
 * <ol>
 *   <li>rate limit per user (LLM10)</li>
 *   <li>redaksi secret &amp; data pribadi (LLM02)</li>
 *   <li>batas panjang input (LLM10)</li>
 *   <li>netralisasi delimiter &lt;data&gt; agar input tidak bisa "keluar" dari blok data (LLM01)</li>
 *   <li>output filter (LLM05) + audit log (setelah redaksi)</li>
 * </ol>
 */
@Component
public class AiGuard {

    private static final Pattern DATA_TAG = Pattern.compile("(?i)<\\s*/?\\s*data\\s*>");

    private final Redactor redactor;
    private final OutputFilter outputFilter;
    private final AiRateLimiter rateLimiter;
    private final AiAuditService audit;
    private final int maxPromptChars;

    public AiGuard(Redactor redactor, OutputFilter outputFilter, AiRateLimiter rateLimiter, AiAuditService audit,
                   AppProperties properties) {
        this.redactor = redactor;
        this.outputFilter = outputFilter;
        this.rateLimiter = rateLimiter;
        this.audit = audit;
        this.maxPromptChars = properties.ai().maxPromptChars();
    }

    /** Redaksi saja (mis. sebelum menyimpan teks ke tabel lain). */
    public String redact(String raw) {
        return redactor.redact(raw);
    }

    /** Guardrail input. Melempar PromptTooLargeException / AiRateLimitException (dan tercatat di audit). */
    public Prepared prepare(CurrentUser user, String feature, String raw) {
        rateLimiter.acquire(user.username());
        Redactor.Result r = redactor.scan(raw == null ? "" : raw);
        String clean = DATA_TAG.matcher(r.text()).replaceAll("[data-tag]");
        Prepared prepared = new Prepared(user, feature, clean, r.redactions(), System.nanoTime());
        if (clean.length() > maxPromptChars) {
            audit.record(new AiAuditService.Entry(user.companyId(), user.username(), feature, null,
                    clean.substring(0, Math.min(clean.length(), 500)), null, r.redactions(),
                    List.of("PROMPT_TOO_LARGE"), AiAuditService.Outcome.BLOCKED, 0L));
            throw new PromptTooLargeException(maxPromptChars);
        }
        return prepared;
    }

    /** Guardrail output + audit sukses / flagged. Jumlah redaksi = input + output. */
    public OutputFilter.Inspection complete(Prepared p, String model, String answer) {
        OutputFilter.Inspection inspection = outputFilter.inspect(answer);
        audit.record(new AiAuditService.Entry(p.user().companyId(), p.user().username(), p.feature(), model,
                p.text(), inspection.text(), p.redactions() + inspection.redactions(), inspection.flags(),
                inspection.flags().isEmpty() ? AiAuditService.Outcome.SUCCESS : AiAuditService.Outcome.FLAGGED,
                p.elapsedMs()));
        return new OutputFilter.Inspection(inspection.text(), inspection.flags(),
                p.redactions() + inspection.redactions());
    }

    /** Catat output terstruktur (entity) tanpa output filter teks. */
    public void completeStructured(Prepared p, String model, Object result, List<String> flags) {
        audit.record(new AiAuditService.Entry(p.user().companyId(), p.user().username(), p.feature(), model,
                p.text(), String.valueOf(result), p.redactions(), flags,
                flags.isEmpty() ? AiAuditService.Outcome.SUCCESS : AiAuditService.Outcome.FLAGGED, p.elapsedMs()));
    }

    public void failed(Prepared p, String model, Exception ex) {
        audit.record(new AiAuditService.Entry(p.user().companyId(), p.user().username(), p.feature(), model,
                p.text(), null, p.redactions(), List.of(ex.getClass().getSimpleName()),
                AiAuditService.Outcome.ERROR, p.elapsedMs()));
    }

    public record Prepared(CurrentUser user, String feature, String text, int redactions, long startNanos) {

        public long elapsedMs() {
            return (System.nanoTime() - startNanos) / 1_000_000;
        }
    }
}
