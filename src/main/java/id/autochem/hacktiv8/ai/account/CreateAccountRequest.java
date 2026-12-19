package id.autochem.hacktiv8.ai.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.24
 */
/** companyId sengaja tidak ada: selalu dari token. */
public record CreateAccountRequest(
        @NotBlank @Pattern(regexp = "\\d{4}", message = "kode akun harus 4 digit") String code,
        @NotBlank @Size(max = 120) String name,
        @NotNull AccountType type) {
}
