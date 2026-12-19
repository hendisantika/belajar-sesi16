package id.autochem.hacktiv8.ai.usecase;

import com.jayway.jsonpath.JsonPath;
import id.autochem.hacktiv8.ai.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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
 * Time: 12.20
 */
class UseCaseIT extends AbstractIntegrationTest {

    private static byte[] png(int seed) {
        byte[] b = new byte[64];
        Arrays.fill(b, (byte) seed);
        b[0] = (byte) 0x89; b[1] = 'P'; b[2] = 'N'; b[3] = 'G'; b[4] = 0x0D; b[5] = 0x0A; b[6] = 0x1A; b[7] = 0x0A;
        return b;
    }

    private static String invoiceJson(String npwp, String no, String dpp, String ppn, String total) {
        return """
                {"vendorName":"PT Kimia Sejahtera","vendorNpwp":"%s","invoiceNumber":"%s",
                 "invoiceDate":"2026-12-05","dueDate":"2027-01-04","dpp":%s,"ppn":%s,"total":%s,
                 "lines":[{"description":"Bahan baku resin","amount":%s}]}""".formatted(npwp, no, dpp, ppn, total, dpp);
    }

    // ------------------------------------------------------------------ UC1
    @Test
    void uc1FakturValidMenjadiJurnalDraftSeimbangBukanPosting() throws Exception {
        chatModel.reply(invoiceJson("01.234.567.8-901.000", "INV-KS-1001", "10000000", "1100000", "11100000"));
        String body = mvc.perform(multipart("/api/v1/invoices/intake")
                        .file(new MockMultipartFile("scan", "faktur.png", "image/png", png(1)))
                        .header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.issues").isEmpty())
                .andExpect(jsonPath("$.status").value("SIAP_REVIEW"))
                .andReturn().getResponse().getContentAsString();
        int journalId = JsonPath.read(body, "$.draftJournalId");

        mvc.perform(get("/api/v1/journals/{id}", journalId).header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.source").value("AI_INVOICE"))
                .andExpect(jsonPath("$.balanced").value(true))
                .andExpect(jsonPath("$.lines[0].accountCode").value("1301"))
                .andExpect(jsonPath("$.lines[1].accountCode").value("1401"))
                .andExpect(jsonPath("$.lines[2].accountCode").value("2101"));
        // file asli & hasil ekstraksi tersimpan untuk audit
        assertThat(jdbc.queryForObject("SELECT octet_length(original_file) FROM invoice_intake WHERE journal_id = ?",
                Integer.class, journalId)).isEqualTo(64);
    }

    @Test
    void uc1FakturBermasalahDitandaiDanTetapDraft() throws Exception {
        chatModel.reply(invoiceJson("09.999.999.9-999.000", "INV-X-1", "10000000", "1100000", "12000000"));
        mvc.perform(multipart("/api/v1/invoices/intake")
                        .file(new MockMultipartFile("scan", "faktur2.png", "image/png", png(2)))
                        .header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PERLU_PERHATIAN"))
                .andExpect(jsonPath("$.issues").value(hasItems("Vendor tidak terdaftar",
                        "DPP + PPN tidak sama dengan total")));
    }

    @Test
    void uc1FakturRangkapDanNominalTakTerbaca() throws Exception {
        String token = login("andi.accountant");
        chatModel.reply(invoiceJson("01.234.567.8-901.000", "INV-KS-2002", "5000000", "550000", "5550000"),
                invoiceJson("01.234.567.8-901.000", "INV-KS-2002", "null", "null", "null"));
        mvc.perform(multipart("/api/v1/invoices/intake")
                        .file(new MockMultipartFile("scan", "a.png", "image/png", png(3)))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isCreated());
        mvc.perform(multipart("/api/v1/invoices/intake")
                        .file(new MockMultipartFile("scan", "b.png", "image/png", png(4)))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.draftJournalId").doesNotExist())
                .andExpect(jsonPath("$.issues").value(hasItems("Nominal tidak lengkap",
                        "Faktur kemungkinan rangkap (nomor sudah pernah diinput)")));
    }

    @Test
    void uc1FileBukanGambarDitolak() throws Exception {
        mvc.perform(multipart("/api/v1/invoices/intake")
                        .file(new MockMultipartFile("scan", "x.png", "image/png", "<?php echo 1; ?>".getBytes()))
                        .header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(status().isBadRequest());
        assertThat(chatModel.prompts()).isEmpty();
    }

    // ------------------------------------------------------------------ UC3
    private String email(String subject, String body) {
        return "{\"from\":\"staf@autochem.co.id\",\"subject\":\"" + subject + "\",\"body\":\"" + body + "\"}";
    }

    @Test
    void uc3TiketYakinLangsungDirutekan() throws Exception {
        chatModel.reply("{\"category\":\"GANGGUAN_SISTEM\",\"priority\":\"P1\",\"summary\":\"Posting gagal\",\"confidence\":0.93}");
        mvc.perform(post("/api/v1/tickets/triage").header("Authorization", bearer(login("andi.accountant")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(email("Tidak bisa posting", "Sejak pagi tidak bisa posting jurnal. password=Rahasia1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestType").value("GANGGUAN_SISTEM"))
                .andExpect(jsonPath("$.priority").value("P1"));
        assertThat(chatModel.lastPrompt().getUserMessage().getText()).doesNotContain("Rahasia1");
        assertThat(jdbc.queryForObject("SELECT body_redacted FROM service_ticket ORDER BY id DESC LIMIT 1",
                String.class)).doesNotContain("Rahasia1");
    }

    @Test
    void uc3RaguAtauOutputRusakMasukTriaseManual() throws Exception {
        String token = login("andi.accountant");
        chatModel.reply("{\"category\":\"AKSES_ROLE\",\"priority\":\"P3\",\"summary\":\"?\",\"confidence\":0.41}",
                "maaf saya tidak yakin");
        mvc.perform(post("/api/v1/tickets/triage").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(email("Tolong", "bisa bantu?")))
                .andExpect(jsonPath("$.requestType").value("TRIAGE_MANUAL"));
        mvc.perform(post("/api/v1/tickets/triage").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(email("Halo", "cek")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestType").value("TRIAGE_MANUAL"));
    }

    @Test
    void uc3EvaluasiAkurasiDenganSetBerlabel() throws Exception {
        chatModel.respondWith(p -> {
            // hanya isi email; instruksi format JSON (berisi nama enum) diabaikan
            String all = p.getUserMessage().getText();
            String t = all.substring(all.indexOf("<email>"), all.indexOf("</email>")).toLowerCase();
            String cat = t.contains("posting") || t.contains("down") || t.contains("lambat") ? "GANGGUAN_SISTEM"
                    : t.contains("akses") ? "AKSES_ROLE" : t.contains("akun") && !t.contains("sop") ? "PERUBAHAN_COA"
                    : t.contains("sop") || t.contains("batas") ? "PERTANYAAN_SOP" : "LAINNYA";
            String prio = cat.equals("GANGGUAN_SISTEM") ? "P1" : cat.equals("PERTANYAAN_SOP") || cat.equals("LAINNYA") ? "P4" : "P3";
            return "{\"category\":\"" + cat + "\",\"priority\":\"" + prio + "\",\"summary\":\"x\",\"confidence\":0.9}";
        });
        mvc.perform(post("/api/v1/tickets/evaluate").header("Authorization", bearer(login("admin.aci"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(10))
                .andExpect(jsonPath("$.categoryAccuracy").value(1.0))
                // "laporan lambat" seharusnya P2: model stub salah -> tercatat sebagai mistake
                .andExpect(jsonPath("$.priorityAccuracy").value(0.9))
                .andExpect(jsonPath("$.mistakes[0]").value(containsString("lambat")));
    }

    // ------------------------------------------------------------------ UC4
    @Test
    void uc4AngkaDariSqlDanNarasiDireviewController() throws Exception {
        String controller = login("rina.controller");
        mvc.perform(get("/api/v1/reports/variance").param("period", "2026-11").header("Authorization", bearer(controller)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[?(@.account == '6201 Beban Pengiriman')].variancePct").value(hasItem(23.5)))
                .andExpect(jsonPath("$[?(@.account == '6101 Beban Gaji')]").isEmpty());

        chatModel.reply("""
                Beban pengiriman naik 23,5% (Rp 412 juta vs anggaran Rp 333 juta), diduga karena kenaikan volume ekspor.
                Penjualan naik 25% menjadi Rp 1.500.000.000. Biaya listrik naik 40% karena tarif baru.""");
        String body = mvc.perform(post("/api/v1/reports/variance/narratives").param("period", "2026-11")
                        .header("Authorization", bearer(controller)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.unverifiedNumbers").value(hasItem("40%")))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");

        // data JSON (bukan angka karangan) yang dikirim ke model
        assertThat(chatModel.lastPrompt().getUserMessage().getText()).contains("412000000");

        mvc.perform(put("/api/v1/reports/variance/narratives/{id}/approve", id).header("Authorization", bearer(controller))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"finalText\":\"Biaya listrik naik 40% karena tarif baru.\"}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(put("/api/v1/reports/variance/narratives/{id}/approve", id).header("Authorization", bearer(controller))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"finalText\":\"Beban pengiriman naik 23,5% (Rp 412 juta vs anggaran Rp 333 juta). Perlu konfirmasi tim logistik.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.approvedBy").value("rina.controller"));
    }

    @Test
    void uc4AccountantTidakBolehMembuatNarasi403() throws Exception {
        mvc.perform(post("/api/v1/reports/variance/narratives").param("period", "2026-11")
                        .header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(status().isForbidden());
    }
}
