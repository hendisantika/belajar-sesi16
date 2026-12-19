package id.autochem.hacktiv8.ai.auth;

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
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
