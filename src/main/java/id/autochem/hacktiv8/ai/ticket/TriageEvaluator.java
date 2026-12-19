package id.autochem.hacktiv8.ai.ticket;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.58
 */
/**
 * "Ukur sebelum dipakai": set evaluasi tiket berlabel dijalankan ulang setiap ganti model/prompt (LLMOps).
 * Di produksi set ini 50-100 tiket lama nyata; di repo ini contoh kecil.
 */
@Service
@RequiredArgsConstructor
public class TriageEvaluator {

    private final TicketTriageService triage;
    private final JsonMapper json;

    public Report evaluate(CurrentUser user) throws IOException {
        List<Labeled> set;
        try (InputStream in = new ClassPathResource("eval/ticket-triage-eval.json").getInputStream()) {
            set = json.readValue(in, new TypeReference<List<Labeled>>() {
            });
        }
        int catOk = 0;
        int prioOk = 0;
        List<String> mistakes = new ArrayList<>();
        for (Labeled l : set) {
            TicketTriage t = triage.classify(user, new IncomingEmail("eval@autochem.local", l.subject(), l.body()));
            boolean c = t != null && t.category() == l.category();
            boolean p = t != null && t.priority() == l.priority();
            catOk += c ? 1 : 0;
            prioOk += p ? 1 : 0;
            if (!c || !p) {
                mistakes.add(l.subject() + ": harap " + l.category() + "/" + l.priority() + ", dapat "
                        + (t == null ? "null" : t.category() + "/" + t.priority()));
            }
        }
        return new Report(set.size(), ratio(catOk, set.size()), ratio(prioOk, set.size()), mistakes);
    }

    private static double ratio(int ok, int total) {
        return total == 0 ? 0 : Math.round(ok * 1000.0 / total) / 1000.0;
    }

    public record Labeled(String subject, String body, Category category, Priority priority) {
    }

    public record Report(int total, double categoryAccuracy, double priorityAccuracy, List<String> mistakes) {
    }
}
