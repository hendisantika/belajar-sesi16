package id.autochem.hacktiv8.ai.agent;

import id.autochem.hacktiv8.ai.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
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
 * Time: 11.10
 */
class ClosingAgentIT extends AbstractIntegrationTest {

    private static boolean hasToolResult(Prompt p) {
        return p.getInstructions().stream().anyMatch(m -> m.getMessageType() == MessageType.TOOL);
    }

    /** Model palsu: putaran 1 minta tool, putaran 2 menyimpulkan (JSON ClosingReport). */
    private void scriptAgent(boolean claimReady) {
        chatModel.respondWithMessage(p -> hasToolResult(p)
                ? new AssistantMessage("""
                {"period":"2026-11","readyToClose":%s,
                 "findings":[{"severity":"HIGH","description":"JV-2026-11-0005 tidak seimbang (12.500.000 vs 12.000.000)",
                              "reference":"JV-2026-11-0005"}],
                 "recommendations":["Koreksi baris kas kecil JV-2026-11-0005 sebelum closing"]}""".formatted(claimReady))
                : AssistantMessage.builder().content("").toolCalls(List.of(
                        new AssistantMessage.ToolCall("call-1", "function", "unbalancedDrafts", "{\"period\":\"2026-11\"}"),
                        new AssistantMessage.ToolCall("call-2", "function", "journalStatusCounts", "{\"period\":\"2026-11\"}")))
                .build());
    }

    @Test
    void agentMemakaiToolReadOnlyDanHasilnyaDiverifikasi() throws Exception {
        scriptAgent(false);
        mvc.perform(post("/api/v1/agents/closing-review").param("period", "2026-11")
                        .header("Authorization", bearer(login("sari.approver"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toolCalls").value(hasItem("unbalancedDrafts(2026-11)")))
                .andExpect(jsonPath("$.aiReport.readyToClose").value(false))
                .andExpect(jsonPath("$.aiReport.findings[0].reference").value("JV-2026-11-0005"))
                .andExpect(jsonPath("$.deterministicCheck.unbalancedDrafts").value(1))
                .andExpect(jsonPath("$.deterministicCheck.readyToClose").value(false))
                .andExpect(jsonPath("$.flags").isEmpty());

        // hasil tool (data nyata) dikirim kembali ke model pada putaran kedua
        String toolResult = chatModel.lastPrompt().getInstructions().stream()
                .filter(m -> m.getMessageType() == MessageType.TOOL).findFirst().orElseThrow().toString();
        assertThat(toolResult).contains("JV-2026-11-0005");

        // agent tidak mengubah data: jurnal tetap DRAFT
        assertThat(jdbc.queryForObject("SELECT status FROM journal WHERE id = 5", String.class)).isEqualTo("DRAFT");
    }

    @Test
    void hanyaToolReadOnlyYangDiberikanDanTanpaParameterCompany() throws Exception {
        scriptAgent(false);
        mvc.perform(post("/api/v1/agents/closing-review").param("period", "2026-11")
                        .header("Authorization", bearer(login("rina.controller"))))
                .andExpect(status().isOk());
        ToolCallingChatOptions options = (ToolCallingChatOptions) chatModel.prompts().getFirst().getOptions();
        List<String> names = options.getToolCallbacks().stream().map(t -> t.getToolDefinition().name()).toList();
        assertThat(names).containsExactlyInAnyOrder("balance", "unbalancedDrafts", "journalStatusCounts");
        for (ToolCallback t : options.getToolCallbacks()) {
            assertThat(t.getToolDefinition().inputSchema()).doesNotContainIgnoringCase("company");
        }
    }

    @Test
    void aiYangMengklaimSiapPadahalDataBelumDitandai() throws Exception {
        scriptAgent(true);
        mvc.perform(post("/api/v1/agents/closing-review").param("period", "2026-11")
                        .header("Authorization", bearer(login("sari.approver"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flags").value(hasItem("AI_CONTRADICTS_DATA")));
    }

    @Test
    void accountantTidakBolehMenjalankanAgent403() throws Exception {
        mvc.perform(post("/api/v1/agents/closing-review").param("period", "2026-11")
                        .header("Authorization", bearer(login("andi.accountant"))))
                .andExpect(status().isForbidden());
    }
}
