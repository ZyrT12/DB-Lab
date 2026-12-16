package ru.study.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.study.rental.model.Car;

public interface CarRepository extends JpaRepository<Car, Long> {}
