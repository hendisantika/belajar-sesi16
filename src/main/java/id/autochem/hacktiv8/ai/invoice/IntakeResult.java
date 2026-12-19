package id.autochem.hacktiv8.ai.invoice;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.42
 */
/** draftJournalId null = draft tidak bisa dibuat (mis. nominal tidak terbaca); selalu butuh review manusia. */
public record IntakeResult(Long intakeId, Long draftJournalId, InvoiceData invoice, List<String> issues,
                           String status) {
}
