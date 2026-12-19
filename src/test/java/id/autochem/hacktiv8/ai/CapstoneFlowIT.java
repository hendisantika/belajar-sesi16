package id.autochem.hacktiv8.ai;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
 * Time: 08.55
 */
/**
 * Evidence capstone end-to-end: Login -> COA -> Journal -> Approve -> Posting (idempotent) -> GL -> Trial Balance,
 * plus satu penolakan business rule, satu 403, dan skenario failure terkontrol.
 */
class CapstoneFlowIT extends AbstractIntegrationTest {

    @Test
    void alurCoaJournalPostingGlTrialBalance() throws Exception {
        String accountant = login("andi.accountant");
        String approver = login("sari.approver");

        // COA: buat akun baru
        mvc.perform(post("/api/v1/accounts").header("Authorization", bearer(accountant))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"6501\",\"name\":\"Beban Sewa Gudang\",\"type\":\"EXPENSE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("6501"));

        // Journal multi-baris (DRAFT)
        String body = mvc.perform(post("/api/v1/journals").header("Authorization", bearer(accountant))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entryDate":"2026-12-02","description":"Sewa gudang Desember",
                                 "lines":[{"accountCode":"6501","debit":30000000},
                                          {"accountCode":"1102","credit":30000000}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.balanced").value(true))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");

        // Approve oleh APPROVER (bukan pembuat)
        mvc.perform(post("/api/v1/journals/{id}/approve", id).header("Authorization", bearer(approver)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Posting idempotent: dikirim dua kali dengan key yang sama -> tetap satu posting
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/v1/journals/{id}/post", id).header("Authorization", bearer(approver))
                            .header("Idempotency-Key", "post-sewa-des-0001"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("POSTED"));
        }

        // GL: saldo berjalan akun sewa
        mvc.perform(get("/api/v1/ledger/6501").param("from", "2026-12-01").param("to", "2026-12-31")
                        .header("Authorization", bearer(accountant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.closingBalance").value(30000000.00));

        // Trial balance seimbang
        mvc.perform(get("/api/v1/reports/trial-balance").param("asOf", "2026-12-31")
                        .header("Authorization", bearer(login("budi.auditor"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balanced").value(true));
    }

    @Test
    void trialBalanceSeedNovemberSeimbangDanDraftTidakIkut() throws Exception {
        mvc.perform(get("/api/v1/reports/trial-balance").param("asOf", "2026-11-30")
                        .header("Authorization", bearer(login("rina.controller"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balanced").value(true))
                .andExpect(jsonPath("$.totalDebit").value(3944000000.00))
                .andExpect(jsonPath("$.totalCredit").value(3944000000.00));
    }

    @Test
    void businessRuleJurnalTidakSeimbangDitolakSaatApprove() throws Exception {
        // jurnal seed #5 adalah draft tidak seimbang
        mvc.perform(post("/api/v1/journals/5/approve").header("Authorization", bearer(login("sari.approver"))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("tidak seimbang")));
    }

    @Test
    void approverTidakBolehMembuatJurnal403() throws Exception {
        String lead = login("sari.approver");
        // segregation of duties via role: approver tidak membuat jurnal
        mvc.perform(post("/api/v1/journals").header("Authorization", bearer(lead))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entryDate":"2026-12-03","description":"x",
                                 "lines":[{"accountCode":"6101","debit":1},{"accountCode":"1101","credit":1}]}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void auditorDitolak403SaatMembuatAkun() throws Exception {
        mvc.perform(post("/api/v1/accounts").header("Authorization", bearer(login("budi.auditor")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"6999\",\"name\":\"Coba\",\"type\":\"EXPENSE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void jurnalDiPeriodeTerkunciDitolak() throws Exception {
        mvc.perform(post("/api/v1/journals").header("Authorization", bearer(login("andi.accountant")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entryDate":"2026-09-15","description":"Koreksi September",
                                 "lines":[{"accountCode":"6101","debit":1000},{"accountCode":"1101","credit":1000}]}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Periode 2026-09 sudah dikunci"));
    }

    @Test
    void jurnalPerusahaanLainTidakTerlihat() throws Exception {
        // jurnal #6 milik company 2
        mvc.perform(get("/api/v1/journals/6").header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void failureTerkontrolMassAssignmentStatusDitolak() throws Exception {
        mvc.perform(post("/api/v1/journals").header("Authorization", bearer(login("andi.accountant")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entryDate":"2026-12-03","description":"x","status":"POSTED",
                                 "lines":[{"accountCode":"6101","debit":1},{"accountCode":"1101","credit":1}]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.stackTrace").doesNotExist());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM journal WHERE description = 'x'", Long.class)).isZero();
    }
}
