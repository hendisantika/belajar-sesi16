package id.autochem.hacktiv8.ai.agent;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.02
 */
/** Output terstruktur agent: temuan &amp; rekomendasi, BUKAN aksi. */
public record ClosingReport(String period, boolean readyToClose, List<Finding> findings,
                            List<String> recommendations) {

    public record Finding(String severity, String description, String reference) {
    }
}
