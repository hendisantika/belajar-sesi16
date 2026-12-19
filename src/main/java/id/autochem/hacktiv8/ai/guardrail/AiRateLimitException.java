package id.autochem.hacktiv8.ai.guardrail;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.21
 */
public class AiRateLimitException extends RuntimeException {

    public AiRateLimitException() {
        super("Batas permintaan AI per menit tercapai, coba lagi sebentar lagi");
    }
}
