package id.autochem.hacktiv8.ai.user;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 07.31
 */
/**
 * Role dengan prinsip least privilege (segregation of duties).
 * <ul>
 *   <li>ACCOUNTANT : COA, jurnal DRAFT, upload faktur, asisten SOP</li>
 *   <li>APPROVER   : approve &amp; posting jurnal (bukan jurnal buatannya sendiri), agent closing</li>
 *   <li>CONTROLLER : laporan, narasi variance (draft AI) &amp; menyetujuinya</li>
 *   <li>AUDITOR    : hanya baca laporan &amp; audit log AI</li>
 *   <li>ADMIN      : kunci periode, ingest dokumen SOP ke knowledge base</li>
 *   <li>DEVELOPER  : meminta review kode AI, mengusulkan perubahan</li>
 *   <li>TECH_LEAD  : reviewer manusia: klasifikasi saran AI &amp; approval gate merge</li>
 * </ul>
 */
public enum Role {
    ACCOUNTANT, APPROVER, CONTROLLER, AUDITOR, ADMIN, DEVELOPER, TECH_LEAD
}
