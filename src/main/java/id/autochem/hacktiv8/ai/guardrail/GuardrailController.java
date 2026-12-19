package id.autochem.hacktiv8.ai.guardrail;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.34
 */
@Tag(name = "4. AI Guardrails")
@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class GuardrailController {

    private final GuardedAssistant assistant;
    private final AiAuditService audit;

    @Operation(summary = "Tanya asisten kode (input diredaksi, instruksi dipisah dari data, output difilter)")
    @PostMapping("/ask")
    @PreAuthorize("hasAnyRole('DEVELOPER','TECH_LEAD')")
    public AskResponse ask(@Valid @RequestBody AskRequest request) {
        OutputFilter.Inspection result = assistant.ask(CurrentUser.get(), request.question());
        return new AskResponse(result.text(), result.flags(), result.redactions());
    }

    @Operation(summary = "Audit log panggilan AI (prompt & respons sudah diredaksi)")
    @GetMapping("/audit")
    @PreAuthorize("hasAnyRole('AUDITOR','ADMIN','TECH_LEAD')")
    public List<AiAuditService.AuditRow> audit(@RequestParam(defaultValue = "50") int limit) {
        return audit.recent(CurrentUser.get().companyId(), limit);
    }

    public record AskRequest(@NotBlank String question) {
    }

    public record AskResponse(String answer, List<String> guardrailFlags, int redactions) {
    }
}
