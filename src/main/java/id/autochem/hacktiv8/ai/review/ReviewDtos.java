package id.autochem.hacktiv8.ai.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.07
 */
public final class ReviewDtos {

    private ReviewDtos() {
    }

    public record CreateReviewRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank String diff,
            @Size(max = 500) String aiAssistedParts) {
    }

    public record ClassifyRequest(
            @NotNull SuggestionCategory category,
            @NotNull SuggestionDecision decision,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record EvidenceRequest(
            @NotNull Boolean testsPassed,
            @NotNull Boolean securityPassed,
            @Size(max = 4000) String note) {
    }

    public record DecisionRequest(@NotBlank @Size(max = 500) String note) {
    }

    public record SuggestionResponse(int seq, String suggestion, SuggestionCategory hintCategory, String hintReason,
                                     SuggestionCategory category, SuggestionDecision decision, String reason,
                                     String classifiedBy, Instant classifiedAt) {
        static SuggestionResponse from(AiSuggestion s) {
            return new SuggestionResponse(s.getSeq(), s.getSuggestion(), s.getHintCategory(), s.getHintReason(),
                    s.getCategory(), s.getDecision(), s.getReason(), s.getClassifiedBy(), s.getClassifiedAt());
        }
    }

    public record ReviewResponse(Long id, String title, String requestedBy, String aiAssistedParts, String aiModel,
                                 String aiReview, ReviewStatus status, Boolean testsPassed, Boolean securityPassed,
                                 String evidenceNote, String decidedBy, Instant decidedAt, String decisionNote,
                                 List<String> gateBlockers, List<SuggestionResponse> suggestions,
                                 List<String> guardrailFlags) {
        static ReviewResponse from(CodeChangeReview r, List<String> flags) {
            return new ReviewResponse(r.getId(), r.getTitle(), r.getRequestedBy(), r.getAiAssistedParts(),
                    r.getAiModel(), r.getAiReview(), r.getStatus(), r.getTestsPassed(), r.getSecurityPassed(),
                    r.getEvidenceNote(), r.getDecidedBy(), r.getDecidedAt(), r.getDecisionNote(),
                    r.getStatus() == ReviewStatus.AI_REVIEWED ? r.gateBlockers(null) : List.of(),
                    r.getSuggestions().stream().map(SuggestionResponse::from).toList(), flags);
        }
    }

    public record ReviewSummary(Long id, String title, String requestedBy, ReviewStatus status, Instant decidedAt) {
        static ReviewSummary from(CodeChangeReview r) {
            return new ReviewSummary(r.getId(), r.getTitle(), r.getRequestedBy(), r.getStatus(), r.getDecidedAt());
        }
    }
}
