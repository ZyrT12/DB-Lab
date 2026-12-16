package ru.study.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.study.rental.model.ContractStatus;
import ru.study.rental.model.RentalContract;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface RentalContractRepository extends JpaRepository<RentalContract, Long> {
    @Override
    @EntityGraph(attributePaths = {"client", "car"})
    Optional<RentalContract> findById(Long id);

    // Derived query: Spring Data формирует запрос из имени метода.
    List<RentalContract> findByStatusOrderByIdAsc(ContractStatus status);

    // JPQL: все договоры с данными клиента и автомобиля без N+1.
    @Query("""
            select r from RentalContract r
            join fetch r.client
            join fetch r.car
            order by r.id
            """)
    List<RentalContract> findAllWithClientAndCar();

    // Native SQL: выручка по завершённым договорам конкретного автомобиля.
    @Query(value = """
            select coalesce(sum(r.total_cost), 0)
            from rental_contracts r
            join cars c on c.id = r.car_id
            where c.registration_number = :registrationNumber
              and r.status = 'COMPLETED'
            """, nativeQuery = true)
    BigDecimal sumCompletedCostByCar(@Param("registrationNumber") String registrationNumber);
}
