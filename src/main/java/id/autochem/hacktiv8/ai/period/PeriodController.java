package id.autochem.hacktiv8.ai.period;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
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
 * Time: 08.30
 */
@Tag(name = "1. COA")
@RestController
@RequestMapping("/api/v1/periods")
@RequiredArgsConstructor
public class PeriodController {

    private final AccountingPeriodRepository periods;
    private final PeriodService periodService;

    @GetMapping
    public List<PeriodResponse> list() {
        return periods.findByCompanyIdOrderByPeriod(CurrentUser.get().companyId()).stream()
                .map(PeriodResponse::from).toList();
    }

    @Operation(summary = "Kunci periode (ADMIN). Agent AI tidak pernah boleh memanggil ini.")
    @PostMapping("/{period}/lock")
    @PreAuthorize("hasRole('ADMIN')")
    public PeriodResponse lock(@PathVariable YearMonth period) {
        CurrentUser user = CurrentUser.get();
        return PeriodResponse.from(periodService.lock(user.companyId(), period, user.username()));
    }

    public record PeriodResponse(String period, PeriodStatus status, String lockedBy, Instant lockedAt) {
        static PeriodResponse from(AccountingPeriod p) {
            return new PeriodResponse(p.getPeriod(), p.getStatus(), p.getLockedBy(), p.getLockedAt());
        }
    }
}
