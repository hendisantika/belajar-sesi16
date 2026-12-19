package id.autochem.hacktiv8.ai.variance;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 12.15
 */
class NumberVerifierTest {

    private final NumberVerifier verifier = new NumberVerifier();
    private final YearMonth nov = YearMonth.of(2026, 11);
    private final List<VarianceLine> data = List.of(new VarianceLine("6201 Beban Pengiriman",
            new BigDecimal("412000000.00"), new BigDecimal("333600000.00"), new BigDecimal("78400000.00"),
            new BigDecimal("23.50")));

    @Test
    void contohOutputSlideLolosCekAngka() {
        String text = "Beban pengiriman naik 23,5% (Rp 412 juta vs anggaran Rp 333 juta), diduga karena kenaikan "
                + "volume ekspor pada November 2026. Perlu konfirmasi tim logistik.";
        assertThat(verifier.unverified(text, data, nov)).isEmpty();
    }

    @Test
    void formatLengkapDanSelisihJugaDikenali() {
        assertThat(verifier.unverified("Selisih Rp 78,4 juta atau Rp 78.400.000 pada akun 6201.", data, nov)).isEmpty();
    }

    @Test
    void angkaKaranganDitandai() {
        assertThat(verifier.unverified("Beban pengiriman naik 30% menjadi Rp 500 juta.", data, nov))
                .containsExactly("30%", "500 juta");
    }
}
