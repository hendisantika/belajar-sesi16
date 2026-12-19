package id.autochem.hacktiv8.ai.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 07.45
 */
/** Swagger UI hanya untuk lab/dev; dimatikan di profil prod. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Accounting AI Service - Sesi 16")
                        .version("v1")
                        .description("Local LLM (Ollama) + Spring AI dengan guardrails & human-in-the-loop: "
                                + "asisten SOP (RAG), agent closing read-only, ekstraksi faktur, triase tiket, "
                                + "narasi variance, AI code review + approval gate, dan capstone "
                                + "COA -> Journal -> Posting -> GL -> Trial Balance. "
                                + "Login di POST /api/v1/auth/login lalu klik Authorize."))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
