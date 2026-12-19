package id.autochem.hacktiv8.ai.journal;

import id.autochem.hacktiv8.ai.AbstractIntegrationTest;
import id.autochem.hacktiv8.ai.period.PeriodService;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 12.45
 */
/**
 * Saran AI #7 (VALID, UBAH) dari review: buktikan dengan test bahwa kegagalan di tengah bulk posting
 * me-rollback SEMUA jurnal (tidak ada posting sebagian).
 */
class BulkPostRollbackIT extends AbstractIntegrationTest {

    @MockitoSpyBean
    PeriodService periods;

    @Test
    void gagalDiTengahMakaSemuaRollback() throws Exception {
        String accountant = login("andi.accountant");
        String approver = login("sari.approver");
        int a = BulkPostSupport.approvedJournal(mvc, accountant, approver, "2026-10-05", 1_000_000);
        int b = BulkPostSupport.approvedJournal(mvc, accountant, approver, "2026-10-06", 2_000_000);

        // panggilan assertOpen ke-3 (jurnal kedua di dalam loop) gagal
        AtomicInteger calls = new AtomicInteger();
        doAnswer(inv -> {
            if (calls.incrementAndGet() == 3) {
                throw new IllegalStateException("simulasi kegagalan sistem di tengah bulk posting");
            }
            return inv.callRealMethod();
        }).when(periods).assertOpen(anyLong(), any(LocalDate.class));

        mvc.perform(post("/api/v1/journals/post-approved").param("period", "2026-10")
                        .header("Authorization", bearer(approver)))
                .andExpect(status().isInternalServerError());
        assertThat(jdbc.queryForList("SELECT status FROM journal WHERE id IN (?, ?)", String.class, a, b))
                .containsOnly("APPROVED");
    }
}
