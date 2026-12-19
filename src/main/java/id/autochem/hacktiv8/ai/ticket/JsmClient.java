package id.autochem.hacktiv8.ai.ticket;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.53
 */
/** Integrasi Jira Service Management (Sesi 15). requestType "TRIAGE_MANUAL" = antrian triase manusia. */
public interface JsmClient {

    String TRIAGE_MANUAL = "TRIAGE_MANUAL";

    String create(Long companyId, String createdBy, IncomingEmail mail, String requestType, Priority priority,
                  TicketTriage ai);
}
