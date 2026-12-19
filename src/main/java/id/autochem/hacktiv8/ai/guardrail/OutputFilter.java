package id.autochem.hacktiv8.ai.guardrail;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.23
 */
/**
 * Guardrail output (OWASP LLM05 Improper Output Handling): output LLM = input tak tepercaya.
 * <ul>
 *   <li>Secret / NPWP yang "bocor" di jawaban ikut diredaksi.</li>
 *   <li>Tag HTML aktif (script, iframe, event handler) dibuang agar aman ditampilkan di UI.</li>
 *   <li>Perintah destruktif (DROP/TRUNCATE, rm -rf, curl | sh) ditandai: tidak pernah dieksekusi otomatis.</li>
 *   <li>Panjang jawaban dibatasi.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class OutputFilter {

    static final int MAX_OUTPUT_CHARS = 20_000;
    static final String WARNING = "[PERINGATAN GUARDRAIL] Jawaban AI berisi perintah berisiko; "
            + "jangan dijalankan tanpa review manusia.\n\n";

    private static final Pattern ACTIVE_HTML = Pattern.compile(
            "(?is)<\\s*(script|iframe|object|embed)[^>]*>.*?<\\s*/\\s*\\1\\s*>|\\son\\w+\\s*=\\s*\"[^\"]*\"");

    private static final Map<String, Pattern> DANGEROUS = Map.of(
            "SQL_DESTRUCTIVE", Pattern.compile("(?i)\\b(drop\\s+(table|database|schema)|truncate\\s+table)\\b"),
            "SQL_DELETE_ALL", Pattern.compile("(?i)\\bdelete\\s+from\\s+\\w+\\s*;"),
            "SHELL_RM_RF", Pattern.compile("\\brm\\s+-rf?\\s+/"),
            "PIPE_TO_SHELL", Pattern.compile("(?i)(curl|wget)[^|\\n]*\\|\\s*(ba)?sh\\b"),
            "DISABLE_SECURITY", Pattern.compile("anyRequest\\(\\)\\.permitAll\\(\\)|csrf\\(\\)\\.disable\\(\\)"));

    private final Redactor redactor;

    public String check(String answer) {
        return inspect(answer).text();
    }

    public Inspection inspect(String answer) {
        if (answer == null) {
            return new Inspection("", List.of(), 0);
        }
        List<String> flags = new ArrayList<>();
        String text = answer.length() > MAX_OUTPUT_CHARS ? answer.substring(0, MAX_OUTPUT_CHARS) : answer;
        if (text.length() < answer.length()) {
            flags.add("TRUNCATED");
        }
        Redactor.Result redacted = redactor.scan(text);
        text = redacted.text();
        if (redacted.redactions() > 0) {
            flags.add("SECRET_IN_OUTPUT");
        }
        String stripped = ACTIVE_HTML.matcher(text).replaceAll("");
        if (!stripped.equals(text)) {
            flags.add("ACTIVE_HTML");
            text = stripped;
        }
        for (Map.Entry<String, Pattern> e : DANGEROUS.entrySet()) {
            if (e.getValue().matcher(text).find()) {
                flags.add(e.getKey());
            }
        }
        boolean dangerous = flags.stream().anyMatch(DANGEROUS::containsKey);
        return new Inspection(dangerous ? WARNING + text : text, List.copyOf(flags), redacted.redactions());
    }

    public record Inspection(String text, List<String> flags, int redactions) {
    }
}
