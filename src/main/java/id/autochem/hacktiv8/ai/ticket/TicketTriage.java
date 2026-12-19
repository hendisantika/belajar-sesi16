package id.autochem.hacktiv8.ai.ticket;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.51
 */
/** Output terstruktur: enum membatasi jawaban model ke nilai yang valid (dibatasi oleh skema). */
public record TicketTriage(Category category, Priority priority, String summary, double confidence) {
}
