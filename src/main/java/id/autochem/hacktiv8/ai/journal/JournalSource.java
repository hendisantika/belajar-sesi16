package id.autochem.hacktiv8.ai.journal;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.31
 */
/** AI_INVOICE = draft hasil ekstraksi faktur oleh model; tetap melewati approve &amp; posting manusia. */
public enum JournalSource {
    MANUAL, AI_INVOICE
}
