package id.autochem.hacktiv8.ai.auth;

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
 * Time: 07.41
 */
public record LoginRequest(
        @NotBlank @Size(max = 60) String username,
        @NotBlank @Size(max = 128) String password) {

    /** Password tidak pernah ikut tercetak di log. */
    @Override
    public String toString() {
        return "LoginRequest{username='" + username + "'}";
    }
}
