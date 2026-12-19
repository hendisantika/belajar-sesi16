package id.autochem.hacktiv8.ai.rag;

import id.autochem.hacktiv8.ai.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Clock;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.50
 */
/** Memori percakapan punya masa simpan (data minimization): riwayat lebih tua dari retensi dihapus tiap malam. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatMemoryRetentionJob {

    private final JdbcClient jdbc;
    private final AppProperties properties;
    private final Clock clock;

    @Scheduled(cron = "${app.ai.chat-memory-retention-cron:0 30 1 * * *}")
    public int purge() {
        Timestamp cutoff = Timestamp.from(clock.instant().minus(properties.ai().chatMemoryRetention()));
        int deleted = jdbc.sql("DELETE FROM spring_ai_chat_memory WHERE \"timestamp\" < :cutoff")
                .param("cutoff", cutoff).update();
        log.info("purge memori chat: {} pesan lebih tua dari {} dihapus", deleted, cutoff);
        return deleted;
    }
}
