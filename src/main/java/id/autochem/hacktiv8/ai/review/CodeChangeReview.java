package id.autochem.hacktiv8.ai.review;

import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.03
 */
/**
 * Satu perubahan kode yang direview AI lalu diputuskan manusia. Approval gate dijaga di domain:
 * AI tidak pernah bisa meng-approve, dan approval tanpa evidence ditolak.
 */
@Entity
@Table(name = "code_change_review")
@Getter
@NoArgsConstructor
public class CodeChangeReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long companyId;

    private String title;

    private String diffRedacted;

    private String aiAssistedParts;

    private String requestedBy;

    private String aiModel;

    private String aiReview;

    @Enumerated(EnumType.STRING)
    private ReviewStatus status = ReviewStatus.AI_REVIEWED;

    private Boolean testsPassed;

    private Boolean securityPassed;

    private String evidenceNote;

    private String decidedBy;

    private Instant decidedAt;

    private String decisionNote;

    @OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seq")
    private List<AiSuggestion> suggestions = new ArrayList<>();

    public CodeChangeReview(Long companyId, String title, String diffRedacted, String aiAssistedParts,
                            String requestedBy, String aiModel, String aiReview) {
        this.companyId = companyId;
        this.title = title;
        this.diffRedacted = diffRedacted;
        this.aiAssistedParts = aiAssistedParts;
        this.requestedBy = requestedBy;
        this.aiModel = aiModel;
        this.aiReview = aiReview;
    }

    void addSuggestion(String text, SuggestionHeuristics.Hint hint) {
        suggestions.add(new AiSuggestion(this, suggestions.size() + 1, text, hint));
    }

    void classify(int seq, SuggestionCategory category, SuggestionDecision decision, String reason, String by,
                  Instant at) {
        assertOpen();
        AiSuggestion s = suggestions.stream().filter(x -> x.getSeq() == seq).findFirst()
                .orElseThrow(() -> new BusinessRuleException("Saran #" + seq + " tidak ada"));
        s.classify(category, decision, reason, by, at);
    }

    void recordEvidence(boolean testsPassed, boolean securityPassed, String note) {
        assertOpen();
        this.testsPassed = testsPassed;
        this.securityPassed = securityPassed;
        this.evidenceNote = note;
    }

    /** Daftar alasan gate belum terpenuhi (kosong = boleh di-approve). */
    public List<String> gateBlockers(String approver) {
        List<String> blockers = new ArrayList<>();
        if (status != ReviewStatus.AI_REVIEWED) {
            blockers.add("Review sudah diputuskan: " + status);
        }
        if (approver != null && approver.equals(requestedBy)) {
            blockers.add("Pengusul perubahan tidak boleh meng-approve perubahannya sendiri");
        }
        long pending = suggestions.stream().filter(s -> s.getCategory() == SuggestionCategory.PENDING).count();
        if (pending > 0) {
            blockers.add(pending + " saran AI belum diklasifikasi manusia");
        }
        if (!Boolean.TRUE.equals(testsPassed)) {
            blockers.add("Test unit & integration belum terbukti hijau");
        }
        if (!Boolean.TRUE.equals(securityPassed)) {
            blockers.add("Security check (SAST/SCA/secret scan) belum terbukti lulus");
        }
        return blockers;
    }

    void approve(String approver, String note, Instant at) {
        List<String> blockers = gateBlockers(approver);
        if (!blockers.isEmpty()) {
            throw new BusinessRuleException("Approval gate belum terpenuhi: " + String.join("; ", blockers));
        }
        decide(ReviewStatus.APPROVED, approver, note, at);
    }

    void reject(String reviewer, String note, Instant at) {
        assertOpen();
        decide(ReviewStatus.REJECTED, reviewer, note, at);
    }

    private void decide(ReviewStatus status, String by, String note, Instant at) {
        this.status = status;
        this.decidedBy = by;
        this.decisionNote = note;
        this.decidedAt = at;
    }

    private void assertOpen() {
        if (status != ReviewStatus.AI_REVIEWED) {
            throw new BusinessRuleException("Review sudah diputuskan: " + status);
        }
    }
}
