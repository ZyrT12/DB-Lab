package ru.study.rental.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractRequest(@NotNull @Positive Long clientId, @NotNull @Positive Long carId,
        @NotNull LocalDate startDate, @NotNull LocalDate endDate,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal totalCost) {}
