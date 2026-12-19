package id.autochem.hacktiv8.ai.journal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.36
 */
/** Tidak ada field status / companyId / createdBy: semuanya ditentukan server (anti mass assignment). */
public record CreateJournalRequest(
        @NotNull LocalDate entryDate,
        @NotBlank @Size(max = 255) String description,
        @NotEmpty @Size(max = 100) List<@Valid JournalLineRequest> lines) {
}
