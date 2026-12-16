package ru.study.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.study.rental.model.Branch;
import java.util.List;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    // JPQL: загрузить филиалы вместе с автомобилями и паспортами.
    @Query("""
            select distinct b from Branch b
            left join fetch b.cars c
            left join fetch c.passport
            order by b.id
            """)
    List<Branch> findWithCarsAndPassports();
}
