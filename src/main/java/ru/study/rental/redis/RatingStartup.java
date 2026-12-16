package ru.study.rental.redis;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@ConditionalOnProperty(name = "rental.rating.startup", havingValue = "true", matchIfMissing = true)
public class RatingStartup implements ApplicationRunner {
    private final CarRatingService rating;
    public RatingStartup(CarRatingService rating) { this.rating = rating; }
    @Override public void run(ApplicationArguments args) { rating.rebuild(); }
}
