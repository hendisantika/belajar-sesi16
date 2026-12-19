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
 * Time: 08.45
 */
/** Buku besar satu akun: saldo awal + mutasi POSTED dengan saldo berjalan (mengikuti saldo normal akun). */
public record GeneralLedger(String accountCode, String accountName, LocalDate from, LocalDate to,
                            BigDecimal openingBalance, List<Entry> entries, BigDecimal closingBalance) {

    public record Entry(LocalDate date, String journalNo, String description, BigDecimal debit, BigDecimal credit,
                        BigDecimal runningBalance) {
    }
}
