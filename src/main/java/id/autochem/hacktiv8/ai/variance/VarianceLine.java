package id.autochem.hacktiv8.ai.variance;

import java.math.BigDecimal;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 12.05
 */
public record VarianceLine(String account, BigDecimal actual, BigDecimal budget,
                           BigDecimal variance, BigDecimal variancePct) {
}
