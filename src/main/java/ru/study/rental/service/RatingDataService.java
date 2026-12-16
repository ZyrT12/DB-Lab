package ru.study.rental.service;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.study.rental.model.Car;

@Service
public class RatingDataService {
    public record CarCard(Long id, String name, String registrationNumber) {}
    public record Score(Long id, BigDecimal amount) {}
    private final EntityManager em;
    public RatingDataService(EntityManager em) { this.em = em; }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public List<Score> scores() {
        // Все договоры, независимо от статуса: это сумма договоров, не выручка.
        return em.createQuery("""
                select c.id, sum(r.totalCost) from Car c
                left join c.contracts r group by c.id
                """, Object[].class).getResultList().stream()
                .map(row -> new Score((Long) row[0], row[1] == null ? BigDecimal.ZERO : (BigDecimal) row[1])).toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, CarCard> cars(List<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return em.createQuery("select c from Car c where c.id in :ids", Car.class)
                .setParameter("ids", ids).getResultList().stream().map(c ->
                        new CarCard(c.getId(), c.getBrand() + " " + c.getModel(), c.getRegistrationNumber()))
                .collect(Collectors.toMap(CarCard::id, c -> c));
    }
}
