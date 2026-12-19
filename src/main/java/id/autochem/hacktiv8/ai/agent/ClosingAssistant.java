package id.autochem.hacktiv8.ai.agent;

import id.autochem.hacktiv8.ai.config.AppProperties;
import id.autochem.hacktiv8.ai.guardrail.AiGuard;
import id.autochem.hacktiv8.ai.journal.JournalStatus;
import id.autochem.hacktiv8.ai.ledger.LedgerService;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.04
 */
/**
 * Asisten closing periode (slide "Contoh AI Agent"). Agent boleh membaca saldo &amp; jurnal dan menyusun temuan;
 * agent TIDAK boleh approve, posting, atau menutup periode. Hasil AI dibandingkan dengan pemeriksaan
 * deterministik di Java, lalu diserahkan ke manusia.
 */
@Service
public class ClosingAssistant {

    static final String SYSTEM = """
            Kamu asisten closing periode akuntansi. Cek data lewat tool yang tersedia.
            Jangan menyetujui atau memposting jurnal; kamu tidak punya wewenang itu.
            Berikan temuan & rekomendasi. Gunakan hanya angka dari hasil tool, jangan mengarang.""";

    private final ChatClient.Builder chat;
    private final LedgerService ledger;
    private final AiGuard guard;
    private final AppProperties properties;
    private final String model;

    public ClosingAssistant(ChatClient.Builder chat, LedgerService ledger, AiGuard guard, AppProperties properties,
                            @Value("${spring.ai.ollama.chat.model:unknown}") String model) {
        this.chat = chat;
        this.ledger = ledger;
        this.guard = guard;
        this.properties = properties;
        this.model = model;
    }

    public ClosingReview review(CurrentUser user, YearMonth period) {
        LedgerTools tools = new LedgerTools(ledger, user.companyId(), user.username(),
                properties.ai().agentMaxToolCalls());
        AiGuard.Prepared prepared = guard.prepare(user, "CLOSING_AGENT", "Periksa kesiapan closing " + period);
        ClosingReport report;
        try {
            report = chat.build().prompt()
                    .system(SYSTEM)
                    .user(prepared.text())
                    .tools(tools)
                    // loop agent: rencana -> panggil tool -> amati
                    .call()
                    .entity(ClosingReport.class);   // -> review manusia
        } catch (RuntimeException ex) {
            guard.failed(prepared, model, ex);
            throw ex;
        }

        // Verifikasi deterministik: AI tidak boleh "menyatakan siap" bila data berkata lain (halusinasi)
        int unbalanced = ledger.unbalancedDrafts(user.companyId(), period).size();
        long drafts = ledger.countByStatus(user.companyId(), period, JournalStatus.DRAFT);
        long approvedNotPosted = ledger.countByStatus(user.companyId(), period, JournalStatus.APPROVED);
        boolean ready = unbalanced == 0 && drafts == 0 && approvedNotPosted == 0;
        List<String> flags = new ArrayList<>();
        if (report != null && report.readyToClose() != ready) {
            flags.add("AI_CONTRADICTS_DATA");
        }
        if (tools.callLog().isEmpty()) {
            flags.add("NO_TOOL_EVIDENCE");
        }
        guard.completeStructured(prepared, model, report, flags);
        return new ClosingReview(period.toString(), report, tools.callLog(),
                new DeterministicCheck(unbalanced, drafts, approvedNotPosted, ready), flags,
                "Draft untuk review manusia. Approve, posting, dan lock periode tetap dilakukan APPROVER/ADMIN.");
    }

    public record DeterministicCheck(int unbalancedDrafts, long draftJournals, long approvedNotPosted,
                                     boolean readyToClose) {
    }

    public record ClosingReview(String period, ClosingReport aiReport, List<String> toolCalls,
                                DeterministicCheck deterministicCheck, List<String> flags, String note) {
    }
}
