package id.autochem.hacktiv8.ai.journal;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.37
 */
public record JournalResponse(Long id, String journalNo, LocalDate entryDate, String description,
                              JournalStatus status, JournalSource source, String reviewIssues,
                              String createdBy, String approvedBy, Instant approvedAt, String postedBy,
                              Instant postedAt, BigDecimal totalDebit, BigDecimal totalCredit, boolean balanced,
                              List<Line> lines) {

    public record Line(int lineNo, String accountCode, String accountName, String description,
                       BigDecimal debit, BigDecimal credit) {
    }

    public static JournalResponse from(Journal j) {
        List<Line> lines = j.getLines().stream()
                .map(l -> new Line(l.getLineNo(), l.getAccount().getCode(), l.getAccount().getName(),
                        l.getDescription(), l.getDebit(), l.getCredit()))
                .toList();
        return new JournalResponse(j.getId(), j.getJournalNo(), j.getEntryDate(), j.getDescription(), j.getStatus(),
                j.getSource(), j.getReviewIssues(), j.getCreatedBy(), j.getApprovedBy(), j.getApprovedAt(),
                j.getPostedBy(), j.getPostedAt(), j.totalDebit(), j.totalCredit(), j.isBalanced(), lines);
    }
}
