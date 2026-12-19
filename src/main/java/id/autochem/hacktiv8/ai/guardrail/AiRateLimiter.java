package id.autochem.hacktiv8.ai.guardrail;

import id.autochem.hacktiv8.ai.config.AppProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 09.22
 */
/**
 * Rate limit sederhana per user (fixed window 1 menit). Di produksi lapisan utamanya di API gateway
 * (Spring Cloud Gateway RequestRateLimiter + Redis); ini lapisan pertahanan kedua di service.
 */
@Component
public class AiRateLimiter {

    private final int limit;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public AiRateLimiter(AppProperties properties, Clock clock) {
        this.limit = properties.ai().requestsPerMinute();
        this.clock = clock;
    }

    public void acquire(String username) {
        long minute = clock.millis() / 60_000;
        Window w = windows.compute(username, (k, old) ->
                old == null || old.minute() != minute ? new Window(minute, 1) : new Window(minute, old.count() + 1));
        if (w.count() > limit) {
            throw new AiRateLimitException();
        }
    }

    private record Window(long minute, int count) {
    }
}
