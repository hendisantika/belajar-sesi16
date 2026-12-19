package id.autochem.hacktiv8.ai.guardrail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.40
 */
/** Unit test wajib: setiap pola redaksi dibuktikan benar-benar menyamarkan data sensitif. */
class RedactorTest {

    private final Redactor redactor = new Redactor();

    @Test
    void contohDariSlide() {
        assertThat(redactor.redact("password=abc")).isEqualTo("password=[REDACTED]");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "spring.datasource.password: S3cr3t!          | S3cr3t!",
            "API_KEY=sk-live-1234567890                   | sk-live-1234567890",
            "client-secret = abcDEF123                    | abcDEF123",
            "token:ghp_AAAABBBBCCCCDDDD                   | ghp_AAAABBBBCCCCDDDD",
            "jdbc:postgresql://accounting:Rahasia9@db/acc | Rahasia9",
            "Authorization: Bearer abcdefghijklmnopqrstuvwxyz123456 | abcdefghijklmnopqrstuvwxyz123456",
            "key AKIAIOSFODNN7EXAMPLE dipakai             | AKIAIOSFODNN7EXAMPLE"
    })
    void secretTersamarkan(String input, String secret) {
        Redactor.Result r = redactor.scan(input.strip());
        assertThat(r.text()).doesNotContain(secret.strip());
        assertThat(r.redactions()).isPositive();
    }

    @Test
    void npwpTersamarkan() {
        assertThat(redactor.redact("Vendor NPWP 01.234.567.8-901.000 aktif"))
                .isEqualTo("Vendor NPWP [NPWP] aktif");
    }

    @Test
    void jwtTersamarkan() {
        String jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhbmRpIn0.c2lnbmF0dXJlLXRlc3Q";
        assertThat(redactor.redact("token lama " + jwt)).isEqualTo("token lama [JWT]");
    }

    @Test
    void privateKeyTersamarkan() {
        String pem = "-----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASC\n-----END PRIVATE KEY-----";
        assertThat(redactor.redact("key:\n" + pem)).doesNotContain("MIIEvQ").contains("[PRIVATE_KEY]");
    }

    @Test
    void kodeDanAngkaBiasaTidakDiubah() {
        String code = "BigDecimal total = dpp.add(ppn); // 10.000.000 + 1.100.000";
        Redactor.Result r = redactor.scan(code);
        assertThat(r.text()).isEqualTo(code);
        assertThat(r.redactions()).isZero();
    }
}
