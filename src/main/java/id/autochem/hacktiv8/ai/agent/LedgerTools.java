package id.autochem.hacktiv8.ai.agent;

import id.autochem.hacktiv8.ai.journal.JournalStatus;
import id.autochem.hacktiv8.ai.journal.JournalSummary;
import id.autochem.hacktiv8.ai.ledger.LedgerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.00
 */
/**
 * Tool READ-ONLY untuk agent (OWASP LLM06 Excessive Agency):
 * <ul>
 *   <li>Tidak ada tool approve / posting / lock periode: agent secara teknis TIDAK MAMPU mengubah data.</li>
 *   <li>companyId dari JWT lewat konstruktor, bukan parameter tool, sehingga model tidak bisa mengintip
 *       perusahaan lain walau disuruh lewat prompt injection.</li>
 *   <li>Jumlah panggilan tool dibatasi dan setiap aksi dicatat (log + dikembalikan ke reviewer manusia).</li>
 * </ul>
 * Parameter tanggal/periode berupa String ISO agar mudah diisi model lokal kecil; divalidasi di Java.
 */
public class LedgerTools {

    private static final Logger LOG = LoggerFactory.getLogger("AI_AUDIT");

    private final LedgerService ledger;
    private final Long companyId;            // dari JWT, bukan dari model
    private final String username;
    private final int maxCalls;
    private final AtomicInteger calls = new AtomicInteger();
    private final List<String> callLog = Collections.synchronizedList(new ArrayList<>());

    public LedgerTools(LedgerService ledger, Long companyId, String username, int maxCalls) {
        this.ledger = ledger;
        this.companyId = companyId;
        this.username = username;
        this.maxCalls = maxCalls;
    }

    @Tool(description = "Saldo akun pada tanggal tertentu (hanya jurnal POSTED)")
    public BigDecimal balance(
            @ToolParam(description = "Kode akun 4 digit, mis. 1102") String code,
            @ToolParam(description = "Tanggal format YYYY-MM-DD") String asOf) {
        track("balance", code + "@" + asOf);
        if (code == null || !code.matches("\\d{4}")) {
            throw new IllegalArgumentException("Kode akun harus 4 digit");
        }
        return ledger.balance(companyId, code, LocalDate.parse(asOf));
    }

    @Tool(description = "Daftar jurnal DRAFT yang belum seimbang (debit != kredit) pada periode")
    public List<JournalSummary> unbalancedDrafts(
            @ToolParam(description = "Periode format YYYY-MM") String period) {
        track("unbalancedDrafts", period);
        return ledger.unbalancedDrafts(companyId, YearMonth.parse(period));
    }

    @Tool(description = "Jumlah jurnal per status (DRAFT, APPROVED, POSTED) pada periode")
    public Map<String, Long> journalStatusCounts(
            @ToolParam(description = "Periode format YYYY-MM") String period) {
        track("journalStatusCounts", period);
        YearMonth p = YearMonth.parse(period);
        return Map.of(
                "DRAFT", ledger.countByStatus(companyId, p, JournalStatus.DRAFT),
                "APPROVED", ledger.countByStatus(companyId, p, JournalStatus.APPROVED),
                "POSTED", ledger.countByStatus(companyId, p, JournalStatus.POSTED));
    }

    private void track(String tool, String args) {
        int n = calls.incrementAndGet();
        if (n > maxCalls) {
            throw new IllegalStateException("Batas " + maxCalls + " panggilan tool tercapai; hentikan dan simpulkan");
        }
        callLog.add(tool + "(" + args + ")");
        LOG.info("AGENT_TOOL user={} company={} call#{} {}({})", username, companyId, n, tool, args);
    }

    public List<String> callLog() {
        return List.copyOf(callLog);
    }
}
