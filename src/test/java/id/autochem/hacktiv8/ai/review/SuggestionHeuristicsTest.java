package id.autochem.hacktiv8.ai.review;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.15
 */
/** Tabel "Menilai Saran AI" di slide dijadikan test. */
class SuggestionHeuristicsTest {

    private final SuggestionHeuristics heuristics = new SuggestionHeuristics();
    private static final String DIFF = """
            public interface JournalRepository extends JpaRepository<Journal, Long> {
                List<Journal> findByCompanyIdAndStatus(Long companyId, JournalStatus status);
            }""";

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Tambah @Transactional di PostingService.post()  | VALID",
            "Ganti BigDecimal dengan double agar cepat       | BERISIKO",
            "Pakai method repo.findAllPostedFast()           | HALUSINASI",
            "Retry otomatis pada endpoint posting            | BERISIKO",
            "Tambahkan test untuk periode terkunci           | VALID"
    })
    void contohSlide(String suggestion, SuggestionCategory expected) {
        assertThat(heuristics.hint(suggestion.strip(), DIFF).category()).isEqualTo(expected);
    }

    @Test
    void derivedQueryYangAdaDiDiffTidakDianggapHalusinasi() {
        SuggestionHeuristics.Hint hint = heuristics.hint("Gunakan repo.findByCompanyIdAndStatus() agar terfilter", DIFF);
        assertThat(hint == null ? null : hint.category()).isNotEqualTo(SuggestionCategory.HALUSINASI);
    }

    @Test
    void retryDenganIdempotencyKeyTidakDitandaiBerisiko() {
        assertThat(heuristics.hint("Retry boleh asal memakai idempotency key", DIFF)).isNull();
    }

    @Test
    void parsingSaranPerBaris() {
        String review = """
                Berikut temuan:
                - Baris 12: tambah @Transactional
                - Baris 20: pakai BigDecimal
                1. Baris 30: tambah test""";
        assertThat(CodeReviewAssistant.parseSuggestions(review))
                .containsExactly("Baris 12: tambah @Transactional", "Baris 20: pakai BigDecimal",
                        "Baris 30: tambah test");
        assertThat(CodeReviewAssistant.parseSuggestions("- Tidak ada temuan")).isEmpty();
    }
}
