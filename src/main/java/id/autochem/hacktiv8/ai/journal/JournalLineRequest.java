package id.autochem.hacktiv8.ai.journal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.35
 */
public record JournalLineRequest(
        @NotBlank String accountCode,
        @Size(max = 255) String description,
        @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal debit,
        @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal credit) {
}
