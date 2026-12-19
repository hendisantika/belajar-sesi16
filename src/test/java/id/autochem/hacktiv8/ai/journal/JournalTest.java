package id.autochem.hacktiv8.ai.journal;

import id.autochem.hacktiv8.ai.account.Account;
import id.autochem.hacktiv8.ai.account.AccountType;
import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.00
 */
class JournalTest {

    private final Account beban = new Account(1L, "6101", "Beban Gaji", AccountType.EXPENSE);
    private final Account kas = new Account(1L, "1101", "Kas", AccountType.ASSET);
    private final Instant now = Instant.parse("2026-12-19T01:00:00Z");

    private Journal draft(String debit, String credit) {
        Journal j = new Journal(1L, "JV-1", LocalDate.of(2026, 12, 1), "Gaji", JournalSource.MANUAL, "andi");
        j.addLine(beban, null, new BigDecimal(debit), null);
        j.addLine(kas, null, null, new BigDecimal(credit));
        return j;
    }

    @Test
    void postingDuaKaliTidakMembuatPostingGanda() {
        Journal j = draft("100.00", "100.00");
        j.approve("sari", now);
        assertThat(j.post("sari", "key-1", now)).isTrue();
        assertThat(j.post("sari", "key-1", now)).isFalse();
        assertThat(j.getStatus()).isEqualTo(JournalStatus.POSTED);
    }

    @Test
    void tidakSeimbangTidakBisaDiapprove() {
        assertThatThrownBy(() -> draft("100.00", "90.00").approve("sari", now))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("tidak seimbang");
    }

    @Test
    void pembuatTidakBolehApprove() {
        assertThatThrownBy(() -> draft("100.00", "100.00").approve("andi", now))
                .hasMessageContaining("Segregation of duties");
    }

    @Test
    void postingTanpaApproveDitolak() {
        assertThatThrownBy(() -> draft("100.00", "100.00").post("sari", null, now))
                .hasMessageContaining("APPROVED");
    }

    @Test
    void barisDebitDanKreditSekaligusDitolak() {
        Journal j = draft("1", "1");
        assertThatThrownBy(() -> j.addLine(kas, null, BigDecimal.ONE, BigDecimal.ONE))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void presisiBigDecimalTerjaga() {
        Journal j = new Journal(1L, "JV-2", LocalDate.of(2026, 12, 1), "x", JournalSource.MANUAL, "andi");
        j.addLine(beban, null, new BigDecimal("0.10"), null);
        j.addLine(beban, null, new BigDecimal("0.20"), null);
        j.addLine(kas, null, null, new BigDecimal("0.30"));
        assertThat(j.isBalanced()).isTrue();
    }
}
