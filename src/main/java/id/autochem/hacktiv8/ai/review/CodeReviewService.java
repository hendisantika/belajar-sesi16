package id.autochem.hacktiv8.ai.review;

import id.autochem.hacktiv8.ai.common.ResourceNotFoundException;
import id.autochem.hacktiv8.ai.guardrail.AiGuard;
import id.autochem.hacktiv8.ai.guardrail.OutputFilter;
import id.autochem.hacktiv8.ai.review.ReviewDtos.*;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.08
 */
/**
 * Workflow AI review: sanitasi (redaksi diff) -> prompt scope (system prompt reviewer, diff sebagai data)
 * -> review AI lokal -> klasifikasi manusia -> evidence test &amp; security -> approval gate -> audit log.
 */
@Service
@RequiredArgsConstructor
public class CodeReviewService {

    private final CodeReviewAssistant assistant;
    private final SuggestionHeuristics heuristics;
    private final CodeChangeReviewRepository reviews;
    private final AiGuard guard;
    private final Clock clock;

    /** Panggilan model dilakukan DI LUAR transaksi DB (tidak menahan koneksi selama inference). */
    public ReviewResponse requestReview(CurrentUser user, CreateReviewRequest request) {
        AiGuard.Prepared clean = guard.prepare(user, "CODE_REVIEW", request.diff());
        OutputFilter.Inspection output;
        try {
            output = guard.complete(clean, assistant.model(), assistant.review(clean.text()));
        } catch (RuntimeException ex) {
            guard.failed(clean, assistant.model(), ex);
            throw ex;
        }
        return save(user, request, clean.text(), output);
    }

    /** Satu aggregate (review + saran) disimpan atomik lewat cascade pada repository.save(). */
    private ReviewResponse save(CurrentUser user, CreateReviewRequest request, String diff, OutputFilter.Inspection output) {
        CodeChangeReview review = new CodeChangeReview(user.companyId(), request.title().strip(), diff,
                request.aiAssistedParts(), user.username(), assistant.model(), output.text());
        for (String s : CodeReviewAssistant.parseSuggestions(output.text())) {
            review.addSuggestion(s, heuristics.hint(s, diff));
        }
        return ReviewResponse.from(reviews.save(review), output.flags());
    }

    @Transactional(readOnly = true)
    public ReviewResponse get(CurrentUser user, Long id) {
        return ReviewResponse.from(load(user, id), List.of());
    }

    @Transactional(readOnly = true)
    public List<ReviewSummary> list(CurrentUser user) {
        return reviews.findTop50ByCompanyIdOrderByIdDesc(user.companyId()).stream().map(ReviewSummary::from).toList();
    }

    @Transactional
    public ReviewResponse classify(CurrentUser user, Long id, int seq, ClassifyRequest request) {
        CodeChangeReview review = load(user, id);
        review.classify(seq, request.category(), request.decision(), request.reason(), user.username(),
                clock.instant());
        return ReviewResponse.from(review, List.of());
    }

    @Transactional
    public ReviewResponse recordEvidence(CurrentUser user, Long id, EvidenceRequest request) {
        CodeChangeReview review = load(user, id);
        review.recordEvidence(request.testsPassed(), request.securityPassed(), request.note());
        return ReviewResponse.from(review, List.of());
    }

    @Transactional
    public ReviewResponse approve(CurrentUser user, Long id, DecisionRequest request) {
        CodeChangeReview review = load(user, id);
        review.approve(user.username(), request.note(), clock.instant());
        return ReviewResponse.from(review, List.of());
    }

    @Transactional
    public ReviewResponse reject(CurrentUser user, Long id, DecisionRequest request) {
        CodeChangeReview review = load(user, id);
        review.reject(user.username(), request.note(), clock.instant());
        return ReviewResponse.from(review, List.of());
    }

    private CodeChangeReview load(CurrentUser user, Long id) {
        return reviews.findByIdAndCompanyId(id, user.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Review tidak ditemukan"));
    }
}
