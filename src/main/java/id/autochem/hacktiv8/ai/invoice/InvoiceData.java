package id.autochem.hacktiv8.ai.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.40
 */
/** Hasil ekstraksi faktur oleh model vision (structured output: JSON -> record). Field tak terbaca = null. */
public record InvoiceData(
        String vendorName, String vendorNpwp,
        String invoiceNumber, LocalDate invoiceDate,
        LocalDate dueDate, BigDecimal dpp,
        BigDecimal ppn, BigDecimal total,
        List<Line> lines) {

    public record Line(String description, BigDecimal amount) {
    }
}
