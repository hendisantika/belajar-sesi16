package id.autochem.hacktiv8.ai.rag;

import id.autochem.hacktiv8.ai.config.AppProperties;
import id.autochem.hacktiv8.ai.guardrail.AiGuard;
import id.autochem.hacktiv8.ai.guardrail.OutputFilter;
import id.autochem.hacktiv8.ai.guardrail.Redactor;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.46
 */
/**
 * Asisten tanya-jawab SOP (Use Case 2): RAG + memori percakapan per user + streaming.
 * company_id &amp; conversation id SELALU dari token, bukan dari input.
 */
@Tag(name = "6. Asisten SOP (RAG)")
@RestController
@RequestMapping("/api/v1/assistant")
public class SopAssistantController {

    private final ChatClient chat;
    private final ChatMemory memory;
    private final AccountingPolicyRag rag;
    private final AiGuard guard;
    private final Redactor redactor;
    private final String model;

    public SopAssistantController(ChatClient.Builder builder, ChatMemory memory, VectorStore store,
                                  AccountingPolicyRag rag, AiGuard guard, Redactor redactor, AppProperties properties,
                                  @Value("${spring.ai.ollama.chat.model:unknown}") String model) {
        this.memory = memory;
        this.rag = rag;
        this.guard = guard;
        this.redactor = redactor;
        this.model = model;
        this.chat = builder
                .defaultSystem(AccountingPolicyRag.SYSTEM)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(memory).build(),     // ingat percakapan
                        QuestionAnswerAdvisor.builder(store)                 // RAG
                                .searchRequest(SearchRequest.builder()
                                        .topK(properties.ai().ragTopK())
                                        .similarityThreshold(properties.ai().ragSimilarityThreshold())
                                        .build())
                                .build())
                .build();
    }

    @Operation(summary = "Chat streaming (SSE) dengan memori percakapan per user")
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("isAuthenticated()")
    public Flux<String> chat(@RequestParam String q, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser user = CurrentUser.fromJwt(jwt);
        String company = user.companyKey();                              // dari token, bukan input
        AiGuard.Prepared clean = guard.prepare(user, "SOP_CHAT", q);
        StringBuilder full = new StringBuilder();
        return chat.prompt().user(clean.text())
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId(user))
                        .param(QuestionAnswerAdvisor.FILTER_EXPRESSION, "company_id == '" + company + "'"))
                .stream().content()                                       // jawaban mengalir per token
                .map(redactor::redact)
                .doOnNext(full::append)
                .doOnComplete(() -> guard.complete(clean, model, full.toString()))
                .doOnError(ex -> guard.failed(clean, model, ex instanceof Exception e ? e : new RuntimeException(ex)));
    }

    @Operation(summary = "Tanya SOP (non-streaming), jawaban + daftar sumber dokumen")
    @PostMapping("/ask")
    @PreAuthorize("isAuthenticated()")
    public AskResponse ask(@Valid @RequestBody AskRequest request) {
        CurrentUser user = CurrentUser.get();
        AiGuard.Prepared clean = guard.prepare(user, "SOP_ASK", request.question());
        try {
            AccountingPolicyRag.Answer answer = rag.ask(clean.text(), user.companyKey());
            OutputFilter.Inspection out = guard.complete(clean, model, answer.answer());
            return new AskResponse(out.text(), answer.sources(), out.flags());
        } catch (RuntimeException ex) {
            guard.failed(clean, model, ex);
            throw ex;
        }
    }

    @Operation(summary = "Hapus riwayat percakapan milik sendiri")
    @DeleteMapping("/memory")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void clearMemory() {
        memory.clear(conversationId(CurrentUser.get()));
    }

    /** Conversation id deterministik per user (maks 36 karakter kolom memori). */
    static String conversationId(CurrentUser user) {
        return UUID.nameUUIDFromBytes(("sop:" + user.companyId() + ":" + user.username())
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    public record AskRequest(@NotBlank String question) {
    }

    public record AskResponse(String answer, List<String> sources, List<String> guardrailFlags) {
    }
}
