package id.autochem.hacktiv8.ai.journal;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.40
 */
@Tag(name = "2. Journal & Posting")
@Validated
@RestController
@RequestMapping("/api/v1/journals")
@RequiredArgsConstructor
public class JournalController {

    private final JournalService journalService;

    @Operation(summary = "Buat jurnal multi-baris (DRAFT)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public JournalResponse create(@Valid @RequestBody CreateJournalRequest request) {
        return journalService.createDraft(CurrentUser.get(), request);
    }

    @Operation(summary = "Daftar jurnal per periode (YYYY-MM)")
    @GetMapping
    public List<JournalResponse> list(@RequestParam YearMonth period) {
        return journalService.list(CurrentUser.get().companyId(), period);
    }

    @GetMapping("/{id}")
    public JournalResponse get(@PathVariable Long id) {
        return journalService.get(CurrentUser.get(), id);
    }

    @Operation(summary = "Approve jurnal (APPROVER, bukan pembuatnya). Wajib seimbang.")
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('APPROVER')")
    public JournalResponse approve(@PathVariable Long id) {
        return journalService.approve(CurrentUser.get(), id);
    }

    @Operation(summary = "Posting jurnal APPROVED ke GL (idempotent, header Idempotency-Key disarankan)")
    @PostMapping("/{id}/post")
    @PreAuthorize("hasRole('APPROVER')")
    public JournalResponse post(@PathVariable Long id,
                                @RequestHeader(name = "Idempotency-Key", required = false)
                                @Pattern(regexp = "[A-Za-z0-9-]{8,80}") String idempotencyKey) {
        return journalService.post(CurrentUser.get(), id, idempotencyKey);
    }

    @Operation(summary = "Bulk posting semua jurnal APPROVED satu periode (closing). Satu transaksi, idempoten.")
    @PostMapping("/post-approved")
    @PreAuthorize("hasRole('APPROVER')")
    public BulkPostResult postApproved(@RequestParam YearMonth period) {
        return new BulkPostResult(period.toString(), journalService.postApproved(CurrentUser.get(), period));
    }

    public record BulkPostResult(String period, int posted) {
    }
}
