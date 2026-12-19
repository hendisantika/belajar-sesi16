package id.autochem.hacktiv8.ai.guardrail;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.20
 */
/**
 * Guardrail input (OWASP LLM02 Sensitive Information Disclosure): data sensitif disamarkan SEBELUM dikirim ke
 * model dan SEBELUM dicatat ke log. Regex untuk pola yang jelas; setiap pola wajib punya unit test.
 * Tambah pola sesuai klasifikasi data perusahaan.
 */
@Component
public class Redactor {

    /** password / secret / token / api key dalam bentuk key=value atau key: value (properties, yml, log). */
    static final Pattern SECRET = Pattern.compile(
            "(?i)\\b(password|passwd|pwd|secret|client[_-]?secret|token|api[_-]?key)(\"?)\\s*[:=]\\s*\"?[^\\s\",;]+");
    /** NPWP format lama 15 digit: 01.234.567.8-901.000 */
    static final Pattern NPWP = Pattern.compile("\\d{2}\\.\\d{3}\\.\\d{3}\\.\\d-\\d{3}\\.\\d{3}");
    /** JWT (header.payload.signature base64url) */
    static final Pattern JWT = Pattern.compile("eyJ[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}");
    /** Bearer token di header Authorization */
    static final Pattern BEARER = Pattern.compile("(?i)\\bBearer\\s+[A-Za-z0-9._~+/=-]{16,}");
    /** AWS access key id */
    static final Pattern AWS_KEY = Pattern.compile("\\b(AKIA|ASIA)[A-Z0-9]{16}\\b");
    /** Private key PEM */
    static final Pattern PRIVATE_KEY = Pattern.compile(
            "-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z ]*PRIVATE KEY-----");
    /** Password di JDBC / connection URL: jdbc:postgresql://user:pass@host */
    static final Pattern URL_CREDENTIAL = Pattern.compile("(?i)(://[^:/\\s@]+):[^@/\\s]+@");

    private record Rule(Pattern pattern, String replacement) {
    }

    private static final List<Rule> RULES = List.of(
            new Rule(PRIVATE_KEY, "[PRIVATE_KEY]"),
            new Rule(JWT, "[JWT]"),
            new Rule(BEARER, "Bearer [REDACTED]"),
            new Rule(SECRET, "$1$2=[REDACTED]"),
            new Rule(URL_CREDENTIAL, "$1:[REDACTED]@"),
            new Rule(AWS_KEY, "[AWS_KEY]"),
            new Rule(NPWP, "[NPWP]"));

    public String redact(String s) {
        return scan(s).text();
    }

    /** Redaksi + jumlah temuan (untuk audit log, tanpa menyimpan nilai aslinya). */
    public Result scan(String s) {
        if (s == null || s.isEmpty()) {
            return new Result(s, 0);
        }
        String out = s;
        int count = 0;
        for (Rule rule : RULES) {
            Matcher m = rule.pattern().matcher(out);
            StringBuilder sb = new StringBuilder();
            while (m.find()) {
                count++;
                m.appendReplacement(sb, rule.replacement());
            }
            m.appendTail(sb);
            out = sb.toString();
        }
        return new Result(out, count);
    }

    public record Result(String text, int redactions) {
    }
}
