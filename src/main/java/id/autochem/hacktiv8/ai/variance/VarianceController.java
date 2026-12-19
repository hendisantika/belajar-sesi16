package id.autochem.hacktiv8.ai.variance;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * Time: 12.10
 */
@Tag(name = "8. Use Case: Faktur, Tiket, Variance")
@RestController
@RequestMapping("/api/v1/reports/variance")
@RequiredArgsConstructor
public class VarianceController {

    private final VarianceNarrativeService service;

    @Operation(summary = "Data budget vs actual (angka dari SQL), top 5 dengan |variance| >= ambang")
    @GetMapping
    @PreAuthorize("hasAnyRole('CONTROLLER','AUDITOR')")
    public List<VarianceLine> top(@RequestParam YearMonth period) {
        return service.topVariances(CurrentUser.get().companyId(), period);
    }

    @Operation(summary = "UC4: draft narasi variance oleh AI + cek angka (DRAFT)")
    @PostMapping("/narratives")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CONTROLLER')")
    public VarianceNarrativeService.NarrativeResponse draft(@RequestParam YearMonth period) {
        return service.draft(CurrentUser.get(), period);
    }

    @GetMapping("/narratives/{id}")
    @PreAuthorize("hasAnyRole('CONTROLLER','AUDITOR')")
    public VarianceNarrativeService.NarrativeResponse get(@PathVariable Long id) {
        return service.get(CurrentUser.get(), id);
    }

    @Operation(summary = "Controller mengedit & menyetujui narasi (angka final wajib ada di data)")
    @PutMapping("/narratives/{id}/approve")
    @PreAuthorize("hasRole('CONTROLLER')")
    public VarianceNarrativeService.NarrativeResponse approve(@PathVariable Long id,
                                                              @Valid @RequestBody ApproveRequest request) {
        return service.approve(CurrentUser.get(), id, request.finalText());
    }

    public record ApproveRequest(@NotBlank @Size(max = 10000) String finalText) {
    }
}
