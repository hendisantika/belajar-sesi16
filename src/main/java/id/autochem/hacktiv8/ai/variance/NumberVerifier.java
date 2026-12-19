package id.autochem.hacktiv8.ai.variance;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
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
 * Time: 12.07
 */
/**
 * Cek angka: setiap angka di narasi AI harus berasal dari data (angka di teks ⊂ data). Mendukung format
 * Indonesia ("412.000.000", "23,5%", "Rp 412 juta", "Rp 78,4 juta"). Toleransi = satu satuan digit terakhir
 * yang ditulis (pembulatan atau pemotongan): "333 juta" cocok dengan 333.600.000, "23,5%" cocok dengan 23,50,
 * tetapi "30%" atau "500 juta" tidak.
 * Angka yang tidak cocok = kemungkinan halusinasi -> ditandai untuk controller.
 */
@Component
public class NumberVerifier {

    private static final Pattern NUMBER = Pattern.compile(
            "(\\d{1,3}(?:\\.\\d{3})+(?:,\\d+)?|\\d+(?:,\\d+)?)\\s*(%|persen|juta|jt|miliar|milyar|M\\b|ribu|rb)?",
            Pattern.CASE_INSENSITIVE);

    public List<String> unverified(String text, List<VarianceLine> data, YearMonth period) {
        Set<BigDecimal> values = new LinkedHashSet<>();
        for (VarianceLine v : data) {
            values.add(v.actual().abs());
            values.add(v.budget().abs());
            values.add(v.variance().abs());
            values.add(v.variancePct().abs());
        }
        List<String> result = new ArrayList<>();
        Matcher m = NUMBER.matcher(text == null ? "" : text);
        while (m.find()) {
            String raw = m.group(1);
            String unit = m.group(2) == null ? "" : m.group(2).toLowerCase(Locale.ROOT);
            // abaikan kode akun (4 digit tanpa unit), tahun/bulan periode, dan bilangan kecil (urutan, jumlah akun)
            if (unit.isEmpty() && (raw.matches("\\d{4}") || isSmallInteger(raw)
                    || raw.equals(String.valueOf(period.getYear())))) {
                continue;
            }
            BigDecimal number = new BigDecimal(raw.replace(".", "").replace(",", "."));
            int decimals = raw.contains(",") ? raw.length() - raw.indexOf(',') - 1 : 0;
            BigDecimal multiplier = switch (unit) {
                case "juta", "jt" -> BigDecimal.valueOf(1_000_000);
                case "miliar", "milyar", "m" -> BigDecimal.valueOf(1_000_000_000);
                case "ribu", "rb" -> BigDecimal.valueOf(1_000);
                default -> BigDecimal.ONE;
            };
            BigDecimal value = number.multiply(multiplier);
            BigDecimal tolerance = multiplier.movePointLeft(decimals);
            boolean ok = values.stream().anyMatch(v -> v.subtract(value).abs().compareTo(tolerance) <= 0);
            if (!ok) {
                result.add(m.group().strip());
            }
        }
        return result;
    }

    private static boolean isSmallInteger(String raw) {
        return raw.matches("\\d{1,2}") && Integer.parseInt(raw) <= 12;
    }
}
