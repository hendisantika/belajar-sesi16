package id.autochem.hacktiv8.ai.review;

import id.autochem.hacktiv8.ai.review.ReviewDtos.*;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
 * Time: 10.09
 */
@Tag(name = "5. HITL Code Review")
@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class CodeReviewController {

    private final CodeReviewService service;

    @Operation(summary = "Kirim diff untuk review awal oleh AI lokal (diff diredaksi dulu)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('DEVELOPER','TECH_LEAD')")
    public ReviewResponse request(@Valid @RequestBody CreateReviewRequest request) {
        return service.requestReview(CurrentUser.get(), request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DEVELOPER','TECH_LEAD','AUDITOR')")
    public List<ReviewSummary> list() {
        return service.list(CurrentUser.get());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DEVELOPER','TECH_LEAD','AUDITOR')")
    public ReviewResponse get(@PathVariable Long id) {
        return service.get(CurrentUser.get(), id);
    }

    @Operation(summary = "Reviewer manusia mengklasifikasi saran AI: VALID / BERISIKO / HALUSINASI + keputusan")
    @PutMapping("/{id}/suggestions/{seq}")
    @PreAuthorize("hasRole('TECH_LEAD')")
    public ReviewResponse classify(@PathVariable Long id, @PathVariable int seq,
                                   @Valid @RequestBody ClassifyRequest request) {
        return service.classify(CurrentUser.get(), id, seq, request);
    }

    @Operation(summary = "Catat evidence verifikasi: test & security check (dari pipeline CI)")
    @PutMapping("/{id}/evidence")
    @PreAuthorize("hasAnyRole('DEVELOPER','TECH_LEAD')")
    public ReviewResponse evidence(@PathVariable Long id, @Valid @RequestBody EvidenceRequest request) {
        return service.recordEvidence(CurrentUser.get(), id, request);
    }

    @Operation(summary = "Approval gate merge (TECH_LEAD, bukan pengusul). Tidak ada auto-merge dari AI.")
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('TECH_LEAD')")
    public ReviewResponse approve(@PathVariable Long id, @Valid @RequestBody DecisionRequest request) {
        return service.approve(CurrentUser.get(), id, request);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('TECH_LEAD')")
    public ReviewResponse reject(@PathVariable Long id, @Valid @RequestBody DecisionRequest request) {
        return service.reject(CurrentUser.get(), id, request);
    }
}
