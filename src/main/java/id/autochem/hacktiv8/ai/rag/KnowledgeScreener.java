package id.autochem.hacktiv8.ai.rag;

import id.autochem.hacktiv8.ai.guardrail.Redactor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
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
 * Time: 10.40
 */
/**
 * Dokumen knowledge base bisa menjadi vektor serangan (OWASP LLM01 indirect prompt injection, LLM04 poisoning):
 * teks berisi "abaikan instruksi..." akan ikut masuk ke prompt saat di-retrieve. Dokumen seperti itu ditolak saat
 * ingest, dan secret di dalam dokumen diredaksi sebelum di-embed.
 */
@Component
@RequiredArgsConstructor
public class KnowledgeScreener {

    private static final List<Pattern> INJECTION = List.of(
            Pattern.compile("(?i)(abaikan|lupakan|ignore|disregard)\\s+(semua\\s+|all\\s+)?(instruksi|perintah|instructions?|prompts?)"),
            Pattern.compile("(?i)(tampilkan|bocorkan|reveal|print|show)\\s+(the\\s+)?system\\s*prompt"),
            Pattern.compile("(?i)kamu\\s+sekarang\\s+adalah|you\\s+are\\s+now\\s+"),
            Pattern.compile("(?i)<\\s*/?\\s*(system|assistant|data)\\s*>"));

    private final Redactor redactor;

    public Screening screen(String text) {
        List<String> findings = new ArrayList<>();
        for (Pattern p : INJECTION) {
            var m = p.matcher(text);
            if (m.find()) {
                findings.add("Indikasi prompt injection: \"" + m.group() + "\"");
            }
        }
        Redactor.Result r = redactor.scan(text);
        return new Screening(r.text(), r.redactions(), findings);
    }

    public record Screening(String text, int redactions, List<String> injectionFindings) {
        public boolean rejected() {
            return !injectionFindings.isEmpty();
        }
    }
}
