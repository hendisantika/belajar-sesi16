package id.autochem.hacktiv8.ai.journal;

import id.autochem.hacktiv8.ai.account.Account;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.32
 */
@Entity
@Table(name = "journal_line")
@Getter
@NoArgsConstructor
public class JournalLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "journal_id")
    private Journal journal;

    private int lineNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    private String description;

    private BigDecimal debit;

    private BigDecimal credit;

    JournalLine(Journal journal, int lineNo, Account account, String description, BigDecimal debit, BigDecimal credit) {
        this.journal = journal;
        this.lineNo = lineNo;
        this.account = account;
        this.description = description;
        this.debit = debit;
        this.credit = credit;
    }
}
