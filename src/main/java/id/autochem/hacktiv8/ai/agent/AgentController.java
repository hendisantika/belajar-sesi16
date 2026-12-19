package id.autochem.hacktiv8.ai.agent;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.06
 */
@Tag(name = "7. Agent Closing")
@RestController
@RequestMapping("/api/v1/agents")
@RequiredArgsConstructor
public class AgentController {

    private final ClosingAssistant closingAssistant;

    @Operation(summary = "Agent memeriksa kesiapan closing (tool read-only) + verifikasi deterministik")
    @PostMapping("/closing-review")
    @PreAuthorize("hasAnyRole('APPROVER','CONTROLLER','ADMIN')")
    public ClosingAssistant.ClosingReview closingReview(@RequestParam YearMonth period) {
        return closingAssistant.review(CurrentUser.get(), period);
    }
}
