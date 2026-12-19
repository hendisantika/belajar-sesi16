package id.autochem.hacktiv8.ai.journal;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
 * Time: 12.40
 */
final class BulkPostSupport {

    private BulkPostSupport() {
    }

    /** Accountant membuat jurnal, approver meng-approve; mengembalikan id jurnal APPROVED. */
    static int approvedJournal(MockMvc mvc, String accountant, String approver, String date, long amount)
            throws Exception {
        String body = mvc.perform(post("/api/v1/journals").header("Authorization", "Bearer " + accountant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entryDate":"%s","description":"Listrik pabrik",
                                 "lines":[{"accountCode":"6301","debit":%d},{"accountCode":"1102","credit":%d}]}"""
                                .formatted(date, amount, amount)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");
        mvc.perform(post("/api/v1/journals/{id}/approve", id).header("Authorization", "Bearer " + approver))
                .andExpect(status().isOk());
        return id;
    }
}
