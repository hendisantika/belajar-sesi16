package id.autochem.hacktiv8.ai.variance;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 12.06
 */
/** Budget vs actual per akun. Semua angka dihitung SQL/Java, BUKAN oleh LLM (LLM lemah aritmetika). */
@Repository
@RequiredArgsConstructor
public class ReportRepository {

    private final JdbcClient jdbc;

    public List<VarianceLine> budgetVsActual(Long companyId, YearMonth period) {
        return jdbc.sql("""
                        SELECT a.code || ' ' || a.name AS account, a.type, b.amount AS budget,
                               COALESCE((SELECT SUM(l.debit) - SUM(l.credit)
                                         FROM journal_line l JOIN journal j ON j.id = l.journal_id
                                         WHERE l.account_id = a.id AND j.status = 'POSTED'
                                           AND j.entry_date BETWEEN :from AND :to), 0) AS net_debit
                        FROM budget b JOIN account a ON a.id = b.account_id
                        WHERE b.company_id = :c AND b.period = :p
                        ORDER BY a.code""")
                .param("c", companyId).param("p", period.toString())
                .param("from", period.atDay(1)).param("to", period.atEndOfMonth())
                .query((rs, n) -> {
                    BigDecimal netDebit = rs.getBigDecimal("net_debit");
                    boolean debitNormal = "EXPENSE".equals(rs.getString("type")) || "ASSET".equals(rs.getString("type"));
                    BigDecimal actual = (debitNormal ? netDebit : netDebit.negate()).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal budget = rs.getBigDecimal("budget").setScale(2, RoundingMode.HALF_UP);
                    BigDecimal variance = actual.subtract(budget);
                    BigDecimal pct = budget.signum() == 0 ? BigDecimal.ZERO
                            : variance.multiply(BigDecimal.valueOf(100)).divide(budget, 2, RoundingMode.HALF_UP);
                    return new VarianceLine(rs.getString("account"), actual, budget, variance, pct);
                })
                .list();
    }
}
