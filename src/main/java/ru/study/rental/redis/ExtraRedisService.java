package ru.study.rental.redis;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import ru.study.rental.service.CarDetailsService;
import ru.study.rental.service.RatingDataService.CarCard;

@Service
public class ExtraRedisService {
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final CarDetailsService details;
    public ExtraRedisService(StringRedisTemplate redis, ObjectMapper json, CarDetailsService details) {
        this.redis = redis; this.json = json; this.details = details;
    }
    public List<String> recentSearches(Long clientId, String query) {
        String key = "recent:searches:client:" + clientId;
        redis.opsForList().leftPush(key, query);
        redis.opsForList().trim(key, 0, 4);
        redis.expire(key, Duration.ofDays(1));
        return recentSearches(clientId);
    }
    public List<String> recentSearches(Long clientId) {
        var result = redis.opsForList().range("recent:searches:client:" + clientId, 0, -1);
        return result == null ? List.of() : result;
    }
    public long recordView(Long carId) {
        details.car(carId); // Проверка существования в PostgreSQL.
        String key = viewKey(carId);
        Long count = redis.<String,String>opsForHash().increment(key, LocalDate.now(ZoneOffset.UTC).toString(), 1);
        redis.expire(key, Duration.ofDays(30));
        return count == null ? 0 : count;
    }
    public Map<String,String> views(Long carId) { return redis.<String,String>opsForHash().entries(viewKey(carId)); }
    private String viewKey(Long carId) { return "stats:car:" + carId + ":views"; }

    // Ручной cache-aside: только DTO, JSON и 60 секунд жизни ключа.
    public CarCard carCard(Long id) {
        String key = "manual:car:" + id;
        String cached = redis.opsForValue().get(key);
        if (cached != null) {
            try { return json.readValue(cached, CarCard.class); }
            catch (JsonProcessingException e) { redis.delete(key); }
        }
        CarCard card = details.car(id);
        try { redis.opsForValue().set(key, json.writeValueAsString(card), Duration.ofSeconds(60)); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Не удалось сериализовать карточку", e); }
        return card;
    }
}
