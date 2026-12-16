package ru.study.rental.redis;

import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class ContractRateLimiter {
    public static final int LIMIT = 3;
    public static final int WINDOW_SECONDS = 60;
    private final StringRedisTemplate redis;
    // SET NX EX и INCR выполняются атомарно: ключ не потеряет TTL на границе окна.
    private static final DefaultRedisScript<Long> ACQUIRE = new DefaultRedisScript<>("""
            if redis.call('SET', KEYS[1], '1', 'NX', 'EX', ARGV[1]) then
                return 1
            end
            return redis.call('INCR', KEYS[1])
            """, Long.class);
    public ContractRateLimiter(StringRedisTemplate redis) { this.redis = redis; }
    public boolean tryAcquire(Long clientId) {
        Long attempts = redis.execute(ACQUIRE, List.of(key(clientId)), String.valueOf(WINDOW_SECONDS));
        if (attempts == null) throw new IllegalStateException("Redis не вернул результат лимита");
        return attempts <= LIMIT;
    }
    public static String key(Long clientId) { return "rate:contracts:client:" + clientId; }
}
