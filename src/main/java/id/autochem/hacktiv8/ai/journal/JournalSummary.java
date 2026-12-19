package id.autochem.hacktiv8.ai.journal;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.38
 */
/** Ringkasan jurnal (dipakai juga sebagai output tool agent: tanpa data sensitif). */
public record JournalSummary(Long id, String journalNo, LocalDate entryDate, String description,
                             JournalStatus status, BigDecimal totalDebit, BigDecimal totalCredit) {
}
