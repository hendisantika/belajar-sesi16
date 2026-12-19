package id.autochem.hacktiv8.ai.journal;

import id.autochem.hacktiv8.ai.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 12.42
 */
/** Test untuk perubahan hasil HITL review (JournalService.postApproved). */
class BulkPostIT extends AbstractIntegrationTest {

    @Test
    void bulkPostingSemuaApprovedDanIdempoten() throws Exception {
        String accountant = login("andi.accountant");
        String approver = login("sari.approver");
        int a = BulkPostSupport.approvedJournal(mvc, accountant, approver, "2026-12-10", 4_000_000);
        int b = BulkPostSupport.approvedJournal(mvc, accountant, approver, "2026-12-11", 6_000_000);

        mvc.perform(post("/api/v1/journals/post-approved").param("period", "2026-12")
                        .header("Authorization", bearer(approver)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posted").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
        assertThat(jdbc.queryForList("SELECT status FROM journal WHERE id IN (?, ?)", String.class, a, b))
                .containsOnly("POSTED");

        // panggilan ulang tidak memposting ganda
        mvc.perform(post("/api/v1/journals/post-approved").param("period", "2026-12")
                        .header("Authorization", bearer(approver)))
                .andExpect(jsonPath("$.posted").value(0));
    }

    @Test
    void periodeTerkunciDitolakDanDraftTidakIkut() throws Exception {
        mvc.perform(post("/api/v1/journals/post-approved").param("period", "2026-09")
                        .header("Authorization", bearer(login("sari.approver"))))
                .andExpect(status().isUnprocessableContent());
        // November: jurnal 5 masih DRAFT (tidak seimbang) -> tidak ikut terposting
        mvc.perform(post("/api/v1/journals/post-approved").param("period", "2026-11")
                        .header("Authorization", bearer(login("sari.approver"))))
                .andExpect(jsonPath("$.posted").value(0));
        assertThat(jdbc.queryForObject("SELECT status FROM journal WHERE id = 5", String.class)).isEqualTo("DRAFT");
    }

    @Test
    void accountantTidakBolehBulkPosting403() throws Exception {
        mvc.perform(post("/api/v1/journals/post-approved").param("period", "2026-12")
                        .header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(status().isForbidden());
    }
}
