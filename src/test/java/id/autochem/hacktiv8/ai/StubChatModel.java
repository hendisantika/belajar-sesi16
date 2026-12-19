package id.autochem.hacktiv8.ai;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.01
 */
/**
 * Pengganti Ollama di test: tidak butuh GPU/model, hasil deterministik.
 * Jawaban diatur per test (antrian atau fungsi dari prompt) dan setiap prompt yang dikirim direkam,
 * sehingga test bisa membuktikan guardrail (mis. secret sudah diredaksi SEBELUM sampai ke model).
 */
public class StubChatModel implements ChatModel {

    private final Deque<String> queued = new ArrayDeque<>();
    private final List<Prompt> prompts = Collections.synchronizedList(new ArrayList<>());
    private volatile Function<Prompt, String> responder = p -> "OK";

    @Override
    public ChatResponse call(Prompt prompt) {
        prompts.add(prompt);
        String text;
        synchronized (queued) {
            text = queued.isEmpty() ? responder.apply(prompt) : queued.poll();
        }
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        String full = call(prompt).getResult().getOutput().getText();
        return Flux.fromArray(full.split("(?<= )"))
                .map(token -> new ChatResponse(List.of(new Generation(new AssistantMessage(token)))));
    }

    public void reply(String... answers) {
        synchronized (queued) {
            queued.addAll(List.of(answers));
        }
    }

    public void respondWith(Function<Prompt, String> fn) {
        this.responder = fn;
    }

    public List<Prompt> prompts() {
        return List.copyOf(prompts);
    }

    public Prompt lastPrompt() {
        return prompts.getLast();
    }

    public void reset() {
        synchronized (queued) {
            queued.clear();
        }
        prompts.clear();
        responder = p -> "OK";
    }
}
