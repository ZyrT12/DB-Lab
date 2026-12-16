package ru.study.rental.redis;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name="rental.maintenance.enabled", havingValue="true")
public class RatingMaintenance {
    public static final String LOCK = "lock:rebuild-car-rating";
    private static final Logger log = LoggerFactory.getLogger(RatingMaintenance.class);
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                return redis.call('DEL', KEYS[1])
            end
            return 0
            """, Long.class);
    private final StringRedisTemplate redis;
    private final CarRatingService rating;
    public RatingMaintenance(StringRedisTemplate redis, CarRatingService rating) { this.redis = redis; this.rating = rating; }

    @Scheduled(cron="0 * * * * *", zone="UTC")
    public void run() {
        String slot = LOCK + ":slot:" + Instant.now().getEpochSecond() / 60;
        String token = UUID.randomUUID().toString();
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(LOCK, token, Duration.ofSeconds(30)))) {
            log.info("MAINTENANCE SKIPPED: замок занят"); return;
        }
        try {
            // Второй экземпляр может получить уже освобождённый замок: метка минуты исключает повтор.
            if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(slot, "1", Duration.ofMinutes(2)))) {
                log.info("MAINTENANCE SKIPPED: эта минута уже обработана"); return;
            }
            rating.rebuild();
            log.info("MAINTENANCE DONE: рейтинг обновлён");
        } finally { redis.execute(RELEASE, List.of(LOCK), token); }
    }
}
