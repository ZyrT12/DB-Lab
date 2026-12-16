package ru.study.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.study.rental.model.TechnicalPassport;

public interface TechnicalPassportRepository extends JpaRepository<TechnicalPassport, Long> {}
