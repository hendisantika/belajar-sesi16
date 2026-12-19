package id.autochem.hacktiv8.ai.invoice;

import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import id.autochem.hacktiv8.ai.guardrail.AiGuard;
import id.autochem.hacktiv8.ai.journal.JournalService;
import id.autochem.hacktiv8.ai.journal.JournalService.DraftLine;
import id.autochem.hacktiv8.ai.journal.JournalSource;
import id.autochem.hacktiv8.ai.period.PeriodService;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.43
 */
/**
 * Alur: upload -> ekstrak (vision) -> validasi DETERMINISTIK di Java -> jurnal DRAFT + daftar masalah
 * -> review accountant -> approve &amp; posting lewat alur normal. Tidak pernah auto-posting:
 * model bisa salah baca angka, faktur bisa palsu/rangkap, dan segregation of duties tetap berlaku.
 */
@Service
@RequiredArgsConstructor
public class InvoiceIntakeService {

    static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg");
    static final BigDecimal PPN_RATE = new BigDecimal("0.11");   // efektif 11% (12% x DPP nilai lain 11/12)
    static final BigDecimal TOLERANCE = BigDecimal.ONE;

    private final InvoiceExtractor extractor;
    private final JournalService journals;
    private final PeriodService periods;
    private final JdbcClient jdbc;
    private final AiGuard guard;
    private final JsonMapper json;
    private final TransactionTemplate tx;

    public IntakeResult intake(CurrentUser user, String fileName, String contentType, byte[] file) {
        validateFile(contentType, file);
        // gambar tidak bisa diredaksi; guard tetap dipakai untuk rate limit &amp; audit
        AiGuard.Prepared p = guard.prepare(user, "INVOICE_EXTRACT", "[gambar faktur] " + fileName);
        InvoiceData inv;
        try {
            inv = extractor.extract(file, contentType);
        } catch (RuntimeException ex) {
            guard.failed(p, extractor.model(), ex);
            throw ex;
        }
        if (inv == null) {
            inv = new InvoiceData(null, null, null, null, null, null, null, null, List.of());
        }
        String sha = sha256(file);
        List<String> issues = validate(user.companyId(), inv, sha);
        guard.completeStructured(p, extractor.model(), inv, issues.isEmpty() ? List.of() : List.of("VALIDATION_ISSUES"));

        InvoiceData data = inv;
        return tx.execute(status -> {
            Long journalId = draftFromInvoice(user, data, issues);
            Long intakeId = jdbc.sql("""
                            INSERT INTO invoice_intake (company_id, vendor_npwp, invoice_number, journal_id, file_name,
                                content_type, file_sha256, original_file, extracted_json, issues, model, created_by)
                            VALUES (:c, :npwp, :no, :j, :fn, :ct, :sha, :file, :json, :issues, :model, :by)
                            RETURNING id""")
                    .param("c", user.companyId()).param("npwp", data.vendorNpwp()).param("no", data.invoiceNumber())
                    .param("j", journalId).param("fn", fileName).param("ct", contentType).param("sha", sha)
                    .param("file", file).param("json", json.writeValueAsString(data))
                    .param("issues", issues.isEmpty() ? null : String.join("; ", issues))
                    .param("model", extractor.model()).param("by", user.username())
                    .query(Long.class).single();
            return new IntakeResult(intakeId, journalId, data, issues,
                    issues.isEmpty() ? "SIAP_REVIEW" : "PERLU_PERHATIAN");
        });
    }

    /** Validasi DETERMINISTIK (bukan oleh LLM). */
    List<String> validate(Long companyId, InvoiceData inv, String sha) {
        List<String> issues = new ArrayList<>();
        if (inv.total() == null || inv.dpp() == null || inv.ppn() == null) {
            issues.add("Nominal tidak lengkap");
        } else {
            if (inv.dpp().add(inv.ppn()).subtract(inv.total()).abs().compareTo(TOLERANCE) > 0) {
                issues.add("DPP + PPN tidak sama dengan total");
            }
            BigDecimal expectedPpn = inv.dpp().multiply(PPN_RATE).setScale(0, RoundingMode.HALF_UP);
            if (expectedPpn.subtract(inv.ppn()).abs().compareTo(TOLERANCE) > 0) {
                issues.add("PPN tidak sesuai tarif efektif 11% (seharusnya " + expectedPpn.toPlainString() + ")");
            }
            if (inv.total().signum() <= 0) {
                issues.add("Total harus positif");
            }
        }
        if (inv.vendorNpwp() == null || countVendor(companyId, inv.vendorNpwp()) == 0) {
            issues.add("Vendor tidak terdaftar");
        }
        if (inv.invoiceNumber() == null) {
            issues.add("Nomor faktur tidak terbaca");
        } else if (inv.vendorNpwp() != null && jdbc.sql("""
                        SELECT count(*) FROM invoice_intake
                        WHERE company_id = :c AND vendor_npwp = :n AND invoice_number = :no""")
                .param("c", companyId).param("n", inv.vendorNpwp()).param("no", inv.invoiceNumber())
                .query(Long.class).single() > 0) {
            issues.add("Faktur kemungkinan rangkap (nomor sudah pernah diinput)");
        }
        if (jdbc.sql("SELECT count(*) FROM invoice_intake WHERE company_id = :c AND file_sha256 = :s")
                .param("c", companyId).param("s", sha).query(Long.class).single() > 0) {
            issues.add("File yang sama sudah pernah diupload");
        }
        if (inv.invoiceDate() == null) {
            issues.add("Tanggal faktur tidak terbaca");
        }
        return issues;
    }

    /**
     * Selalu DRAFT: Dr Persediaan + Dr PPN Masukan, Cr Utang Usaha. Jika nominal/tanggal tidak terbaca atau
     * periode terkunci, draft tidak dibuat dan accountant menginput manual.
     */
    private Long draftFromInvoice(CurrentUser user, InvoiceData inv, List<String> issues) {
        if (inv.dpp() == null || inv.ppn() == null || inv.total() == null || inv.invoiceDate() == null
                || inv.dpp().signum() <= 0 || inv.total().signum() <= 0 || inv.ppn().signum() < 0) {
            return null;
        }
        try {
            periods.assertOpen(user.companyId(), inv.invoiceDate());
        } catch (BusinessRuleException ex) {
            issues.add(ex.getMessage());
            return null;
        }
        List<DraftLine> lines = new ArrayList<>();
        lines.add(new DraftLine("1301", "Persediaan - " + safe(inv.vendorName()), inv.dpp(), null));
        if (inv.ppn().signum() > 0) {
            lines.add(new DraftLine("1401", "PPN Masukan " + safe(inv.invoiceNumber()), inv.ppn(), null));
        }
        lines.add(new DraftLine("2101", "Utang " + safe(inv.vendorName()), null, inv.total()));
        String desc = ("[AI] Faktur " + safe(inv.invoiceNumber()) + " " + safe(inv.vendorName()));
        return journals.createSystemDraft(user.companyId(), user.username(), inv.invoiceDate(),
                desc.length() > 255 ? desc.substring(0, 255) : desc, JournalSource.AI_INVOICE, lines, issues).getId();
    }

    private long countVendor(Long companyId, String npwp) {
        return jdbc.sql("SELECT count(*) FROM vendor WHERE company_id = :c AND npwp = :n AND active")
                .param("c", companyId).param("n", npwp).query(Long.class).single();
    }

    /** Hanya PNG/JPEG yang benar-benar PNG/JPEG (cek magic bytes, bukan percaya Content-Type). */
    static void validateFile(String contentType, byte[] file) {
        if (contentType == null || !ALLOWED_TYPES.contains(contentType) || file == null || file.length < 8) {
            throw new IllegalArgumentException("Hanya file gambar PNG/JPEG yang diizinkan");
        }
        boolean png = (file[0] & 0xFF) == 0x89 && file[1] == 'P' && file[2] == 'N' && file[3] == 'G';
        boolean jpeg = (file[0] & 0xFF) == 0xFF && (file[1] & 0xFF) == 0xD8;
        if (!(png || jpeg)) {
            throw new IllegalArgumentException("Isi file bukan gambar PNG/JPEG yang valid");
        }
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String safe(String s) {
        return s == null ? "?" : s.replaceAll("[\\r\\n\\t]", " ").strip();
    }
}
