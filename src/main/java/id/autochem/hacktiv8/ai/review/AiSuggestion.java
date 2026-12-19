package id.autochem.hacktiv8.ai.review;

import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.02
 */
@Entity
@Table(name = "ai_suggestion")
@Getter
@NoArgsConstructor
public class AiSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id")
    private CodeChangeReview review;

    private int seq;

    private String suggestion;

    @Enumerated(EnumType.STRING)
    private SuggestionCategory hintCategory;

    private String hintReason;

    @Enumerated(EnumType.STRING)
    private SuggestionCategory category = SuggestionCategory.PENDING;

    private String reason;

    @Enumerated(EnumType.STRING)
    private SuggestionDecision decision = SuggestionDecision.PENDING;

    private String classifiedBy;

    private Instant classifiedAt;

    AiSuggestion(CodeChangeReview review, int seq, String suggestion, SuggestionHeuristics.Hint hint) {
        this.review = review;
        this.seq = seq;
        this.suggestion = suggestion;
        if (hint != null) {
            this.hintCategory = hint.category();
            this.hintReason = hint.reason();
        }
    }

    /**
     * Aturan: saran BERISIKO atau HALUSINASI tidak boleh langsung DITERIMA. Berisiko boleh "UBAH"
     * (diterima setelah dimodifikasi, mis. retry + idempotency key), halusinasi hanya boleh ditolak.
     */
    void classify(SuggestionCategory category, SuggestionDecision decision, String reason, String by, Instant at) {
        if (category == SuggestionCategory.PENDING || decision == SuggestionDecision.PENDING) {
            throw new BusinessRuleException("Kategori dan keputusan wajib diisi");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Alasan klasifikasi wajib diisi (evidence review)");
        }
        if (category != SuggestionCategory.VALID && decision == SuggestionDecision.TERIMA) {
            throw new BusinessRuleException("Saran " + category + " tidak boleh diterima apa adanya");
        }
        if (category == SuggestionCategory.HALUSINASI && decision != SuggestionDecision.TOLAK) {
            throw new BusinessRuleException("Saran HALUSINASI hanya boleh ditolak");
        }
        this.category = category;
        this.decision = decision;
        this.reason = reason.strip();
        this.classifiedBy = by;
        this.classifiedAt = at;
    }
}
