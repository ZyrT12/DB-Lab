package ru.study.rental.dto;

import java.util.List;

public record BranchDto(Long id, String name, String address, List<CarDto> cars) {
    public record CarDto(Long id, String brand, String model, String registrationNumber,
                         PassportDto passport) {}
    public record PassportDto(String passportNumber, String vin, int manufactureYear, String color) {}
}
