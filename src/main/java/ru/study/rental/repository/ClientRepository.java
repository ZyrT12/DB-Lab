package ru.study.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.study.rental.model.Client;

public interface ClientRepository extends JpaRepository<Client, Long> {}
