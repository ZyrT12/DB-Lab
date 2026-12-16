package ru.study.rental.web;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import ru.study.rental.redis.ExtraRedisService;
import ru.study.rental.service.CarDetailsService;
import ru.study.rental.service.RatingDataService.CarCard;

@RestController
@RequestMapping("/api")
public class ExtraController {
    private static final String FAVORITES = "favorites";
    private final ExtraRedisService extras;
    private final CarDetailsService cars;
    public ExtraController(ExtraRedisService extras, CarDetailsService cars) { this.extras = extras; this.cars = cars; }

    @GetMapping("/favorites") public List<CarCard> favorites(HttpSession session) {
        return favoriteIds(session).stream().map(cars::car).toList();
    }
    @PostMapping("/favorites/{carId}") public List<CarCard> addFavorite(@PathVariable Long carId, HttpSession session) {
        cars.car(carId);
        List<Long> ids = new ArrayList<>(favoriteIds(session));
        if (!ids.contains(carId)) ids.add(carId);
        session.setAttribute(FAVORITES, ids);
        return ids.stream().map(cars::car).toList();
    }
    @SuppressWarnings("unchecked")
    private List<Long> favoriteIds(HttpSession session) {
        Object ids = session.getAttribute(FAVORITES);
        return ids == null ? List.of() : (List<Long>) ids;
    }
    public record SearchRequest(@NotBlank @Size(max=200) String query) {}
    @PostMapping("/clients/{id}/recent-searches") public List<String> search(@PathVariable Long id, @Valid @RequestBody SearchRequest req) {
        return extras.recentSearches(id, req.query().trim());
    }
    @GetMapping("/clients/{id}/recent-searches") public List<String> recent(@PathVariable Long id) { return extras.recentSearches(id); }
    @PostMapping("/cars/{id}/views") public Map<String,Long> view(@PathVariable Long id) { return Map.of("todayViews", extras.recordView(id)); }
    @GetMapping("/cars/{id}/views") public Map<String,String> views(@PathVariable Long id) { return extras.views(id); }
    @GetMapping("/cars/{id}/card") public CarCard card(@PathVariable Long id) { return extras.carCard(id); }
}
