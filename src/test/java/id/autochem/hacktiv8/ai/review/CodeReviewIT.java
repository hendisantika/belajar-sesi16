package id.autochem.hacktiv8.ai.review;

import com.jayway.jsonpath.JsonPath;
import id.autochem.hacktiv8.ai.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
 * Time: 10.20
 */
/**
 * Change-review evidence: satu perubahan Java -> review AI -> klasifikasi manusia -> test &amp; security -> approve.
 */
class CodeReviewIT extends AbstractIntegrationTest {

    static final String DIFF = """
            --- a/src/main/java/id/autochem/hacktiv8/ai/journal/PostingService.java
            +++ b/src/main/java/id/autochem/hacktiv8/ai/journal/PostingService.java
            @@ -10,6 +10,12 @@
            +    // datasource password=Pr0dPassw0rd jangan sampai bocor
            +    public void post(Long id) {
            +        Journal j = repo.findById(id).orElseThrow();
            +        j.post(currentUser(), null, clock.instant());
            +    }""";

    static final String AI_ANSWER = """
            - Baris 11: Tambah @Transactional di PostingService.post()
            - Baris 12: Ganti BigDecimal dengan double agar cepat
            - Baris 12: Pakai method repo.findAllPostedFast()
            - Baris 13: Retry otomatis pada endpoint posting
            - Baris 13: Tambahkan test untuk periode terkunci""";

    private ResultActions classify(String token, int id, int seq, String category, String decision, String reason)
            throws Exception {
        return mvc.perform(put("/api/v1/reviews/{id}/suggestions/{seq}", id, seq)
                .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"category\":\"" + category + "\",\"decision\":\"" + decision
                        + "\",\"reason\":\"" + reason + "\"}"));
    }

    private int createReview(String devToken) throws Exception {
        chatModel.reply(AI_ANSWER);
        String body = mvc.perform(post("/api/v1/reviews").header("Authorization", bearer(devToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Posting service\",\"aiAssistedParts\":\"PostingService.post\","
                                + "\"diff\":" + tools.jackson.databind.json.JsonMapper.shared()
                                .writeValueAsString(DIFF) + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.suggestions.length()").value(5))
                .andExpect(jsonPath("$.suggestions[0].hintCategory").value("VALID"))
                .andExpect(jsonPath("$.suggestions[1].hintCategory").value("BERISIKO"))
                .andExpect(jsonPath("$.suggestions[2].hintCategory").value("HALUSINASI"))
                .andExpect(jsonPath("$.suggestions[3].hintCategory").value("BERISIKO"))
                .andExpect(jsonPath("$.suggestions[4].hintCategory").value("VALID"))
                .andExpect(jsonPath("$.suggestions[0].category").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void alurReviewLengkapSampaiApprovalGate() throws Exception {
        String dev = login("dewi.dev");
        String lead = login("joko.lead");
        int id = createReview(dev);

        // sanitasi: secret di diff tidak pernah sampai ke model, prompt scope = system reviewer + diff sebagai data
        String sent = chatModel.lastPrompt().getUserMessage().getText();
        assertThat(sent).doesNotContain("Pr0dPassw0rd").contains("password=[REDACTED]").startsWith("<diff>");
        assertThat(chatModel.lastPrompt().getSystemMessage().getText()).contains("reviewer kode Spring Boot");

        // gate menolak: saran belum diklasifikasi, belum ada evidence test & security
        mvc.perform(post("/api/v1/reviews/{id}/approve", id).header("Authorization", bearer(lead))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"lgtm\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("5 saran AI belum diklasifikasi")))
                .andExpect(jsonPath("$.detail").value(containsString("Test unit & integration")));

        // klasifikasi manusia (slide "Menilai Saran AI")
        classify(lead, id, 1, "VALID", "TERIMA", "Sesuai batas transaksi; test rollback lulus").andExpect(status().isOk());
        classify(lead, id, 2, "BERISIKO", "TOLAK", "Merusak presisi uang").andExpect(status().isOk());
        // halusinasi tidak boleh diterima
        classify(lead, id, 3, "HALUSINASI", "TERIMA", "coba").andExpect(status().isUnprocessableContent());
        classify(lead, id, 3, "HALUSINASI", "TOLAK", "Method tidak ada di Spring Data / codebase").andExpect(status().isOk());
        classify(lead, id, 4, "BERISIKO", "UBAH", "Bisa posting ganda tanpa idempotency key; pakai Idempotency-Key")
                .andExpect(status().isOk());
        classify(lead, id, 5, "VALID", "TERIMA", "Menutup celah regresi").andExpect(status().isOk());

        // developer bukan TECH_LEAD: tidak boleh mengklasifikasi / approve
        classify(dev, id, 1, "VALID", "TERIMA", "x").andExpect(status().isForbidden());

        // evidence verifikasi dari pipeline
        mvc.perform(put("/api/v1/reviews/{id}/evidence", id).header("Authorization", bearer(dev))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"testsPassed\":true,\"securityPassed\":true,\"note\":\"mvn test 52/52, gitleaks clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gateBlockers.length()").value(0));

        mvc.perform(post("/api/v1/reviews/{id}/approve", id).header("Authorization", bearer(lead))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Disetujui setelah verifikasi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decidedBy").value("joko.lead"));
    }

    @Test
    void pengusulTidakBolehMengapprovePerubahannyaSendiri() throws Exception {
        String lead = login("joko.lead");   // joko juga DEVELOPER
        int id = createReview(lead);
        for (int seq = 1; seq <= 5; seq++) {
            classify(lead, id, seq, "BERISIKO", "TOLAK", "ditolak").andExpect(status().isOk());
        }
        mvc.perform(put("/api/v1/reviews/{id}/evidence", id).header("Authorization", bearer(lead))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"testsPassed\":true,\"securityPassed\":true}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/reviews/{id}/approve", id).header("Authorization", bearer(lead))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"self approve\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("tidak boleh meng-approve")));
    }

    @Test
    void reviewPerusahaanLainTidakTerlihat() throws Exception {
        int id = createReview(login("dewi.dev"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/reviews/{id}", id).header("Authorization", bearer(login("tono.accountant"))))
                .andExpect(status().isForbidden());
    }
}
