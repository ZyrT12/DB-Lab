package ru.study.rental.dto;

import ru.study.rental.model.ContractStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractDto(Long id, String clientName, String carName, String registrationNumber,
                          LocalDate startDate, LocalDate endDate, BigDecimal totalCost,
                          ContractStatus status, long version) {}
