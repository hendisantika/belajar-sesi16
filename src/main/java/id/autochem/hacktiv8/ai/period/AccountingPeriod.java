package id.autochem.hacktiv8.ai.period;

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
 * Time: 08.27
 */
@Entity
@Table(name = "accounting_period")
@Getter
@NoArgsConstructor
public class AccountingPeriod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long companyId;

    /** format YYYY-MM */
    private String period;

    @Enumerated(EnumType.STRING)
    private PeriodStatus status;

    private String lockedBy;

    private Instant lockedAt;

    public AccountingPeriod(Long companyId, String period) {
        this.companyId = companyId;
        this.period = period;
        this.status = PeriodStatus.OPEN;
    }

    public void lock(String by, Instant at) {
        this.status = PeriodStatus.LOCKED;
        this.lockedBy = by;
        this.lockedAt = at;
    }

    public boolean isLocked() {
        return status == PeriodStatus.LOCKED;
    }
}
