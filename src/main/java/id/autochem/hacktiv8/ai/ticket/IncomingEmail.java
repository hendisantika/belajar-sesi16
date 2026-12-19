package id.autochem.hacktiv8.ai.ticket;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.52
 */
public record IncomingEmail(
        @NotBlank @Email @Size(max = 150) String from,
        @NotBlank @Size(max = 255) String subject,
        @NotBlank @Size(max = 6000) String body) {
}
