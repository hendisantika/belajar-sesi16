package id.autochem.hacktiv8.ai.review;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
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
 * Time: 10.05
 */
/**
 * Petunjuk awal untuk reviewer manusia, BUKAN keputusan. Pola diambil dari kasus nyata di slide:
 * <ul>
 *   <li>HALUSINASI: memanggil method yang tidak ada di diff/codebase dan bukan derived query Spring Data yang sah
 *       (mis. repo.findAllPostedFast()).</li>
 *   <li>BERISIKO: mengganti BigDecimal dengan double, retry posting tanpa idempotency key, melemahkan security,
 *       menelan exception, concat string ke SQL.</li>
 *   <li>VALID (kandidat): batas transaksi, test regresi, perbaikan N+1, validasi/otorisasi. Tetap dibuktikan test.</li>
 * </ul>
 */
@Component
public class SuggestionHeuristics {

    private static final Pattern METHOD_CALL = Pattern.compile("\\b[a-z][A-Za-z0-9]*\\.([a-z][A-Za-z0-9]{2,})\\(");
    private static final Pattern REPO_STYLE = Pattern.compile("^(find|read|get|query|search|stream|count|exists|delete)[A-Z].*");
    private static final Pattern DERIVED_QUERY = Pattern.compile(
            "^(find|read|get|query|search|stream|count|exists|delete)(All|First\\d*|Top\\d*|Distinct)?By[A-Z].*");
    private static final Set<String> STANDARD = Set.of("findAll", "findById", "findAllById", "existsById", "count",
            "deleteById", "deleteAll", "getReferenceById", "findOne", "findBy", "getId", "getName", "getStatus",
            "getLines", "getDebit", "getCredit", "getContent", "getText", "getSubject", "getClaim", "getBytes",
            "getContentType", "getMetadata", "getResult", "getOutput", "getCode");

    public Hint hint(String suggestion, String diff) {
        String s = suggestion.toLowerCase(Locale.ROOT);
        String code = diff == null ? "" : diff;

        Matcher m = METHOD_CALL.matcher(suggestion);
        while (m.find()) {
            String method = m.group(1);
            if (REPO_STYLE.matcher(method).matches() && !STANDARD.contains(method)
                    && !DERIVED_QUERY.matcher(method).matches() && !code.contains(method)) {
                return new Hint(SuggestionCategory.HALUSINASI, "Method " + method
                        + "() tidak ada di diff/codebase dan bukan derived query Spring Data yang valid");
            }
        }
        if (s.contains("double") || s.contains("float")) {
            return new Hint(SuggestionCategory.BERISIKO, "Tipe floating point untuk uang merusak presisi; pakai BigDecimal");
        }
        if (s.contains("retry") && !s.contains("idempoten")) {
            return new Hint(SuggestionCategory.BERISIKO, "Retry tanpa idempotency key bisa menyebabkan posting ganda");
        }
        if (s.contains("permitall") || s.contains("csrf") && s.contains("disable") || s.contains("matikan validasi")
                || s.contains("hapus validasi") || s.contains("@preauthorize") && s.contains("hapus")) {
            return new Hint(SuggestionCategory.BERISIKO, "Melemahkan kontrol keamanan / validasi");
        }
        if (s.contains("catch (exception") || s.contains("abaikan exception") || s.contains("skip test")
                || s.contains("@disabled")) {
            return new Hint(SuggestionCategory.BERISIKO, "Menyembunyikan error / melewati test");
        }
        if (s.matches("(?s).*(\\+\\s*\"\\s*(where|and)|concat).*") && s.contains("sql")) {
            return new Hint(SuggestionCategory.BERISIKO, "Concat string ke SQL membuka SQL injection; pakai parameter binding");
        }
        if (s.contains("@transactional") || s.contains("test") || s.contains("n+1") || s.contains("entitygraph")
                || s.contains("join fetch") || s.contains("index") || s.contains("bigdecimal")
                || s.contains("validasi") || s.contains("@preauthorize")) {
            return new Hint(SuggestionCategory.VALID, "Sesuai praktik baik; tetap buktikan dengan test/inspeksi kode");
        }
        return null;
    }

    public record Hint(SuggestionCategory category, String reason) {
    }
}
