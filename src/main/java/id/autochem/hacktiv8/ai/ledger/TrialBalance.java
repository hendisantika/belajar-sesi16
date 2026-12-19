package id.autochem.hacktiv8.ai.ledger;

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
 * Time: 08.46
 */
/** Neraca saldo per tanggal: total debit harus sama dengan total kredit. */
public record TrialBalance(LocalDate asOf, List<Line> lines, BigDecimal totalDebit, BigDecimal totalCredit,
                           boolean balanced) {

    public record Line(String accountCode, String accountName, String type, BigDecimal debit, BigDecimal credit) {
    }
}
