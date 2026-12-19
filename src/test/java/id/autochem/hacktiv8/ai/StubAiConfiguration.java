package id.autochem.hacktiv8.ai;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.03
 */
/** ChatModel &amp; EmbeddingModel palsu menggantikan Ollama selama test (CI tidak butuh GPU/model). */
@TestConfiguration(proxyBeanMethods = false)
public class StubAiConfiguration {

    @Bean
    @Primary
    StubChatModel stubChatModel() {
        return new StubChatModel();
    }

    @Bean
    @Primary
    StubEmbeddingModel stubEmbeddingModel() {
        return new StubEmbeddingModel();
    }
}
