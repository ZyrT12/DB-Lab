package ru.study.rental.redis;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.DefaultTypedTuple;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;
import ru.study.rental.service.RatingDataService;
import ru.study.rental.web.NotFoundException;

@Service
public class CarRatingService {
    public static final String KEY = "rating:cars:contract-cost";
    private static final DefaultRedisScript<Long> PROMOTE = new DefaultRedisScript<>("""
            redis.call('RENAME', KEYS[1], KEYS[2])
            redis.call('PERSIST', KEYS[2])
            return 1
            """, Long.class);
    private static final Logger log = LoggerFactory.getLogger(CarRatingService.class);
    private final StringRedisTemplate redis;
    private final RatingDataService data;
    public record RatingEntry(long rank, Long carId, String name, String registrationNumber, BigDecimal totalCost) {}
    public CarRatingService(StringRedisTemplate redis, RatingDataService data) { this.redis = redis; this.data = data; }

    // ZADD в новый ZSET, затем атомарная замена ключа. Нет частично заполненного рейтинга.
    public synchronized void rebuild() {
        var scores = data.scores();
        if (scores.isEmpty()) { redis.delete(KEY); return; }
        String temp = KEY + ":tmp:" + UUID.randomUUID();
        Set<ZSetOperations.TypedTuple<String>> tuples = new HashSet<>();
        for (var score : scores) tuples.add(new DefaultTypedTuple<>(score.id().toString(), score.amount().doubleValue()));
        try {
            redis.opsForZSet().add(temp, tuples);
            redis.expire(temp, Duration.ofMinutes(2));
            redis.execute(PROMOTE, List.of(temp, KEY)); // рейтинг без TTL, восстанавливается из БД
        } finally { redis.delete(temp); }
        log.info("Рейтинг автомобилей пересобран из PostgreSQL: {} записей", scores.size());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onContractsChanged(ContractsChanged ignored) {
        try { rebuild(); }
        catch (RuntimeException e) { log.error("Договор сохранён в PostgreSQL, рейтинг требует пересборки", e); }
    }

    public List<RatingEntry> top(int limit) {
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("limit должен быть от 1 до 100");
        var tuples = redis.opsForZSet().reverseRangeWithScores(KEY, 0, limit - 1L);
        if (tuples == null || tuples.isEmpty()) return List.of();
        var ids = tuples.stream().map(t -> Long.valueOf(t.getValue())).toList();
        var cards = data.cars(ids);
        List<RatingEntry> result = new ArrayList<>();
        long rank = 0;
        for (var tuple : tuples) {
            rank++;
            Long id = Long.valueOf(tuple.getValue());
            var car = cards.get(id);
            if (car != null) result.add(new RatingEntry(rank, id, car.name(), car.registrationNumber(), money(tuple.getScore())));
        }
        return result;
    }

    public RatingEntry position(Long carId) {
        String member = carId.toString();
        Long rank = redis.opsForZSet().reverseRank(KEY, member);
        Double score = redis.opsForZSet().score(KEY, member);
        var car = data.cars(List.of(carId)).get(carId);
        if (rank == null || score == null || car == null) throw new NotFoundException("Автомобиль отсутствует в рейтинге: " + carId);
        return new RatingEntry(rank + 1, carId, car.name(), car.registrationNumber(), money(score));
    }
    private BigDecimal money(Double score) { return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP); }
}
