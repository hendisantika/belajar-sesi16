package id.autochem.hacktiv8.ai.journal;

import id.autochem.hacktiv8.ai.account.Account;
import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
 * Time: 08.33
 */
/**
 * Jurnal multi-baris dengan state machine DRAFT -> APPROVED -> POSTED.
 * Aturan bisnis (seimbang, segregation of duties, tidak bisa diubah setelah posting) dijaga di domain,
 * bukan di prompt AI.
 */
@Entity
@Table(name = "journal")
@Getter
@NoArgsConstructor
public class Journal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long companyId;

    private String journalNo;

    private LocalDate entryDate;

    private String description;

    @Enumerated(EnumType.STRING)
    private JournalStatus status;

    @Enumerated(EnumType.STRING)
    private JournalSource source;

    private String reviewIssues;

    private String createdBy;

    private String approvedBy;

    private Instant approvedAt;

    private String postedBy;

    private Instant postedAt;

    private String idempotencyKey;

    @Version
    private long version;

    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo")
    private List<JournalLine> lines = new ArrayList<>();

    public Journal(Long companyId, String journalNo, LocalDate entryDate, String description,
                   JournalSource source, String createdBy) {
        this.companyId = companyId;
        this.journalNo = journalNo;
        this.entryDate = entryDate;
        this.description = description;
        this.source = source;
        this.createdBy = createdBy;
        this.status = JournalStatus.DRAFT;
    }

    public void addLine(Account account, String description, BigDecimal debit, BigDecimal credit) {
        BigDecimal d = debit == null ? BigDecimal.ZERO : debit;
        BigDecimal c = credit == null ? BigDecimal.ZERO : credit;
        if (d.signum() < 0 || c.signum() < 0 || (d.signum() == 0) == (c.signum() == 0)) {
            throw new BusinessRuleException("Setiap baris harus berisi debit ATAU kredit bernilai positif");
        }
        lines.add(new JournalLine(this, lines.size() + 1, account, description, d, c));
    }

    public BigDecimal totalDebit() {
        return lines.stream().map(JournalLine::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalCredit() {
        return lines.stream().map(JournalLine::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean isBalanced() {
        return lines.size() >= 2 && totalDebit().compareTo(totalCredit()) == 0;
    }

    public void markReviewIssues(List<String> issues) {
        this.reviewIssues = issues == null || issues.isEmpty() ? null : String.join("; ", issues);
    }

    public void approve(String approver, Instant at) {
        if (status != JournalStatus.DRAFT) {
            throw new BusinessRuleException("Hanya jurnal DRAFT yang bisa di-approve");
        }
        if (!isBalanced()) {
            throw new BusinessRuleException("Jurnal tidak seimbang: debit " + totalDebit().toPlainString()
                    + " vs kredit " + totalCredit().toPlainString());
        }
        if (approver.equals(createdBy)) {
            throw new BusinessRuleException("Segregation of duties: pembuat jurnal tidak boleh meng-approve");
        }
        this.status = JournalStatus.APPROVED;
        this.approvedBy = approver;
        this.approvedAt = at;
    }

    /**
     * @return true jika posting baru terjadi; false jika jurnal sudah POSTED sebelumnya (idempotent, tidak dobel).
     */
    public boolean post(String poster, String key, Instant at) {
        if (status == JournalStatus.POSTED) {
            return false;
        }
        if (status != JournalStatus.APPROVED) {
            throw new BusinessRuleException("Jurnal harus APPROVED sebelum posting");
        }
        this.status = JournalStatus.POSTED;
        this.postedBy = poster;
        this.postedAt = at;
        this.idempotencyKey = key;
        return true;
    }
}
