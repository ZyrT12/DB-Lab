package ru.study.rental;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import ru.study.rental.redis.CarRatingService;
import ru.study.rental.redis.ContractRateLimiter;
import ru.study.rental.service.RentalService;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"rental.demo.enabled=false", "rental.rating.startup=false", "spring.jpa.properties.hibernate.generate_statistics=true"})
@AutoConfigureMockMvc
class RedisIntegrationTest {
    @Container static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");
    @Container static final GenericContainer<?> redisContainer = new GenericContainer<>(DockerImageName.parse("redis:8.12")).withExposedPorts(6379);
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redisContainer::getHost);
        registry.add("spring.data.redis.port", redisContainer::getFirstMappedPort);
    }
    @Autowired MockMvc mvc;
    @Autowired StringRedisTemplate redis;
    @Autowired RentalService rental;
    @Autowired CarRatingService rating;
    @Autowired EntityManagerFactory emf;
    @BeforeEach void seed() { rental.addDemoData(); }

    @Test void cacheHitTtlAndEviction() throws Exception {
        String key = "cache:branches::all";
        redis.delete(key);
        var stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        mvc.perform(get("/api/branches")).andExpect(status().isOk()).andExpect(jsonPath("$.branches[0].name").value("Центральный"));
        long first = stats.getPrepareStatementCount();
        assertTrue(first > 0);
        mvc.perform(get("/api/branches")).andExpect(status().isOk());
        assertEquals(first, stats.getPrepareStatementCount(), "Повторный GET не должен выполнять SQL");
        Long ttl = redis.getExpire(key, TimeUnit.SECONDS);
        assertNotNull(ttl); assertTrue(ttl > 0 && ttl <= 60);
        mvc.perform(put("/api/branches/1").contentType("application/json").content("{\"address\":\"Новый адрес\"}"))
                .andExpect(status().isOk());
        assertFalse(Boolean.TRUE.equals(redis.hasKey(key)));
        long before = stats.getPrepareStatementCount();
        mvc.perform(get("/api/branches")).andExpect(status().isOk()).andExpect(jsonPath("$.branches[0].address").value("Новый адрес"));
        assertTrue(stats.getPrepareStatementCount() > before);
    }

    @Test void rateLimitAndRatingRecovery() throws Exception {
        redis.delete(ContractRateLimiter.key(1L));
        rating.rebuild();
        long before = rental.getSummary().contracts();
        double score = redis.opsForZSet().score(CarRatingService.KEY, "1");
        for (int i = 0; i < 4; i++) {
            String request = """
                    {"clientId":1,"carId":1,"startDate":"2027-01-0%d","endDate":"2027-01-0%d","totalCost":1000}
                    """.formatted(i+1, i+2);
            mvc.perform(post("/api/contracts").contentType("application/json").content(request))
                    .andExpect(i < 3 ? status().isCreated() : status().isTooManyRequests());
        }
        assertEquals(before+3, rental.getSummary().contracts());
        assertEquals("4", redis.opsForValue().get(ContractRateLimiter.key(1L)));
        Long ttl = redis.getExpire(ContractRateLimiter.key(1L), TimeUnit.SECONDS);
        assertNotNull(ttl); assertTrue(ttl > 0 && ttl <= 60);
        assertEquals(score+3000, redis.opsForZSet().score(CarRatingService.KEY, "1"), 0.001);
        mvc.perform(get("/api/rating/cars/top?limit=1")).andExpect(status().isOk()).andExpect(jsonPath("$[0].carId").value(1));
        mvc.perform(get("/api/rating/cars/1/rank")).andExpect(status().isOk()).andExpect(jsonPath("$.rank").value(1));
        mvc.perform(put("/api/contracts/1/cost").contentType("application/json").content("{\"totalCost\":9500}"))
                .andExpect(status().isOk());
        assertEquals(score+3500, redis.opsForZSet().score(CarRatingService.KEY, "1"), 0.001);
        redis.delete(CarRatingService.KEY);
        assertFalse(Boolean.TRUE.equals(redis.hasKey(CarRatingService.KEY)));
        rating.rebuild();
        assertEquals(score+3500, redis.opsForZSet().score(CarRatingService.KEY, "1"), 0.001);
    }
}
