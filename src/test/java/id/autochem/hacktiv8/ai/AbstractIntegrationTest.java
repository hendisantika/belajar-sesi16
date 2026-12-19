package id.autochem.hacktiv8.ai;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.security.SecureRandom;
import java.util.Base64;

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
 * Time: 08.04
 */
/**
 * Basis integration test: satu Spring context, satu container pgvector, dan model AI stub.
 * Secret JWT dibuat acak per run (tidak ada secret di repository).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, StubAiConfiguration.class})
public abstract class AbstractIntegrationTest {

    protected static final String PASSWORD = "Password123!";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected StubChatModel chatModel;

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        registry.add("app.security.jwt-secret", () -> Base64.getEncoder().encodeToString(b));
        registry.add("app.ai.requests-per-minute", () -> "1000");
        registry.add("spring.ai.ollama.init.pull-model-strategy", () -> "never");
        // embedding stub (bag-of-words) menghasilkan skor kemiripan lebih rendah dari nomic-embed-text
        registry.add("app.ai.rag-similarity-threshold", () -> "0.2");
    }

    @BeforeEach
    void resetModel() {
        chatModel.reset();
    }

    protected String login(String username) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }
}
