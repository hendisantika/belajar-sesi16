package id.autochem.hacktiv8.ai.period;

import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.29
 */
@Service
@RequiredArgsConstructor
public class PeriodService {

    private final AccountingPeriodRepository periods;
    private final Clock clock;

    /** Business rule: tanggal jurnal harus berada di periode yang terdaftar dan belum dikunci. */
    @Transactional(readOnly = true)
    public void assertOpen(Long companyId, LocalDate date) {
        String key = YearMonth.from(date).toString();
        AccountingPeriod period = periods.findByCompanyIdAndPeriod(companyId, key)
                .orElseThrow(() -> new BusinessRuleException("Periode " + key + " belum dibuka"));
        if (period.isLocked()) {
            throw new BusinessRuleException("Periode " + key + " sudah dikunci");
        }
    }

    @Transactional
    public AccountingPeriod lock(Long companyId, YearMonth period, String by) {
        AccountingPeriod p = periods.findByCompanyIdAndPeriod(companyId, period.toString())
                .orElseThrow(() -> new BusinessRuleException("Periode " + period + " belum dibuka"));
        if (!p.isLocked()) {
            p.lock(by, clock.instant());
        }
        return p;
    }
}
