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
/** OWASP LLM10 Unbounded Consumption: input terlalu panjang ditolak sebelum memakan token/GPU. */
public class PromptTooLargeException extends RuntimeException {

    public PromptTooLargeException(int max) {
        super("Input melebihi batas " + max + " karakter");
    }
}
