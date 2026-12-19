package id.autochem.hacktiv8.ai.ticket;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.59
 */
@Tag(name = "8. Use Case: Faktur, Tiket, Variance")
@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketTriageService triage;
    private final TriageEvaluator evaluator;
    private final JdbcClient jdbc;

    @Operation(summary = "UC3: klasifikasi email finance -> tiket JSM (ragu -> TRIAGE_MANUAL)")
    @PostMapping("/triage")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
    public TicketTriageService.TriageResult triage(@Valid @RequestBody IncomingEmail mail) {
        return triage.triage(CurrentUser.get(), mail);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN','AUDITOR')")
    public List<Map<String, Object>> list() {
        return jdbc.sql("""
                        SELECT ticket_key, sender, subject, request_type, priority, ai_category, ai_priority,
                               ai_confidence, created_at
                        FROM service_ticket WHERE company_id = :c ORDER BY id DESC LIMIT 100""")
                .param("c", CurrentUser.get().companyId()).query().listOfRows();
    }

    @Operation(summary = "Jalankan set evaluasi berlabel: akurasi kategori & prioritas (ukur sebelum dipakai)")
    @PostMapping("/evaluate")
    @PreAuthorize("hasRole('ADMIN')")
    public TriageEvaluator.Report evaluate() throws IOException {
        return evaluator.evaluate(CurrentUser.get());
    }
}
