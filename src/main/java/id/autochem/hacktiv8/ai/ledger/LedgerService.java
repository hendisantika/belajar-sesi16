package id.autochem.hacktiv8.ai.ledger;

import id.autochem.hacktiv8.ai.account.Account;
import id.autochem.hacktiv8.ai.account.AccountRepository;
import id.autochem.hacktiv8.ai.account.AccountType;
import id.autochem.hacktiv8.ai.common.ResourceNotFoundException;
import id.autochem.hacktiv8.ai.journal.JournalStatus;
import id.autochem.hacktiv8.ai.journal.JournalSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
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
 * Time: 08.47
 */
/**
 * Query read-only ledger. Semua method menerima companyId dari pemanggil yang SUDAH mengambilnya dari JWT;
 * method ini juga dipakai tool agent AI (LedgerTools) sehingga agent tidak pernah bisa menulis data.
 * Query memakai parameter binding (bukan concat string).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LedgerService {

    private final JdbcClient jdbc;
    private final AccountRepository accounts;

    /** Saldo akun (sesuai saldo normal) dari jurnal POSTED sampai tanggal asOf. */
    public BigDecimal balance(Long companyId, String code, LocalDate asOf) {
        Account account = account(companyId, code);
        BigDecimal[] dc = sums(account.getId(), asOf);
        return signed(account.getType(), dc[0], dc[1]);
    }

    public GeneralLedger generalLedger(Long companyId, String code, LocalDate from, LocalDate to) {
        Account account = account(companyId, code);
        BigDecimal[] opening = sums(account.getId(), from.minusDays(1));
        BigDecimal running = signed(account.getType(), opening[0], opening[1]);
        BigDecimal openingBalance = running;
        List<GeneralLedger.Entry> entries = new ArrayList<>();
        List<Row> rows = jdbc.sql("""
                        SELECT j.entry_date, j.journal_no, COALESCE(l.description, j.description) AS description,
                               l.debit, l.credit
                        FROM journal_line l JOIN journal j ON j.id = l.journal_id
                        WHERE l.account_id = :accountId AND j.status = 'POSTED'
                          AND j.entry_date BETWEEN :from AND :to
                        ORDER BY j.entry_date, j.id, l.line_no""")
                .param("accountId", account.getId()).param("from", from).param("to", to)
                .query(Row.class).list();
        for (Row r : rows) {
            running = running.add(signed(account.getType(), r.debit(), r.credit()));
            entries.add(new GeneralLedger.Entry(r.entryDate(), r.journalNo(), r.description(), r.debit(), r.credit(),
                    running));
        }
        return new GeneralLedger(account.getCode(), account.getName(), from, to, openingBalance, entries, running);
    }

    public TrialBalance trialBalance(Long companyId, LocalDate asOf) {
        List<TbRow> rows = jdbc.sql("""
                        SELECT a.code, a.name, a.type,
                               COALESCE(SUM(l.debit), 0) AS debit, COALESCE(SUM(l.credit), 0) AS credit
                        FROM account a
                        JOIN journal_line l ON l.account_id = a.id
                        JOIN journal j ON j.id = l.journal_id AND j.status = 'POSTED' AND j.entry_date <= :asOf
                        WHERE a.company_id = :companyId
                        GROUP BY a.code, a.name, a.type
                        ORDER BY a.code""")
                .param("companyId", companyId).param("asOf", asOf)
                .query(TbRow.class).list();
        List<TrialBalance.Line> lines = new ArrayList<>();
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        for (TbRow r : rows) {
            BigDecimal net = r.debit().subtract(r.credit());
            if (net.signum() == 0) {
                continue;
            }
            BigDecimal debit = net.signum() > 0 ? net : BigDecimal.ZERO;
            BigDecimal credit = net.signum() < 0 ? net.negate() : BigDecimal.ZERO;
            lines.add(new TrialBalance.Line(r.code(), r.name(), r.type(), debit, credit));
            totalDebit = totalDebit.add(debit);
            totalCredit = totalCredit.add(credit);
        }
        return new TrialBalance(asOf, lines, totalDebit, totalCredit, totalDebit.compareTo(totalCredit) == 0);
    }

    /** Jurnal DRAFT pada periode yang total debit != total kredit (temuan kesiapan closing). */
    public List<JournalSummary> unbalancedDrafts(Long companyId, YearMonth period) {
        return jdbc.sql("""
                        SELECT j.id, j.journal_no, j.entry_date, j.description,
                               COALESCE(SUM(l.debit), 0) AS total_debit, COALESCE(SUM(l.credit), 0) AS total_credit
                        FROM journal j LEFT JOIN journal_line l ON l.journal_id = j.id
                        WHERE j.company_id = :companyId AND j.status = 'DRAFT'
                          AND j.entry_date BETWEEN :from AND :to
                        GROUP BY j.id, j.journal_no, j.entry_date, j.description
                        HAVING COALESCE(SUM(l.debit), 0) <> COALESCE(SUM(l.credit), 0)
                        ORDER BY j.entry_date, j.id""")
                .param("companyId", companyId).param("from", period.atDay(1)).param("to", period.atEndOfMonth())
                .query((rs, n) -> new JournalSummary(rs.getLong("id"), rs.getString("journal_no"),
                        rs.getObject("entry_date", LocalDate.class), rs.getString("description"), JournalStatus.DRAFT,
                        rs.getBigDecimal("total_debit"), rs.getBigDecimal("total_credit")))
                .list();
    }

    /** Jumlah jurnal per status pada periode (untuk ringkasan kesiapan closing). */
    public long countByStatus(Long companyId, YearMonth period, JournalStatus status) {
        return jdbc.sql("""
                        SELECT count(*) FROM journal
                        WHERE company_id = :companyId AND status = :status AND entry_date BETWEEN :from AND :to""")
                .param("companyId", companyId).param("status", status.name())
                .param("from", period.atDay(1)).param("to", period.atEndOfMonth())
                .query(Long.class).single();
    }

    private Account account(Long companyId, String code) {
        return accounts.findByCompanyIdAndCode(companyId, code)
                .orElseThrow(() -> new ResourceNotFoundException("Akun " + code + " tidak ditemukan"));
    }

    private BigDecimal[] sums(Long accountId, LocalDate to) {
        return jdbc.sql("""
                        SELECT COALESCE(SUM(l.debit), 0) AS debit, COALESCE(SUM(l.credit), 0) AS credit
                        FROM journal_line l JOIN journal j ON j.id = l.journal_id
                        WHERE l.account_id = :accountId AND j.status = 'POSTED' AND j.entry_date <= :to""")
                .param("accountId", accountId).param("to", to)
                .query((rs, n) -> new BigDecimal[]{rs.getBigDecimal("debit"), rs.getBigDecimal("credit")})
                .single();
    }

    private static BigDecimal signed(AccountType type, BigDecimal debit, BigDecimal credit) {
        return type.debitNormal() ? debit.subtract(credit) : credit.subtract(debit);
    }

    record Row(LocalDate entryDate, String journalNo, String description, BigDecimal debit, BigDecimal credit) {
    }

    record TbRow(String code, String name, String type, BigDecimal debit, BigDecimal credit) {
    }
}
