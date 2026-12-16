package ru.study.rental.model;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "technical_passports")
public class TechnicalPassport extends BaseEntity {
    @Id
    @SequenceGenerator(name = "technical_passports_ids", sequenceName = "technical_passports_id_seq", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "technical_passports_ids")
    private Long id;

    protected TechnicalPassport() {}

    @Override
    public Long getId() { return id; }

    @Column(name = "passport_number", nullable = false, unique = true)
    private String passportNumber;

    @Column(nullable = false, unique = true, length = 17)
    private String vin;

    @Column(name = "manufacture_year", nullable = false)
    private int manufactureYear;

    @Column(nullable = false)
    private String color;

    public TechnicalPassport(String passportNumber, String vin, int manufactureYear, String color) {
        this.passportNumber = Objects.requireNonNull(passportNumber);
        this.vin = Objects.requireNonNull(vin);
        if (vin.length() != 17) throw new IllegalArgumentException("VIN должен содержать 17 символов");
        this.manufactureYear = manufactureYear;
        this.color = Objects.requireNonNull(color);
    }

    public String getPassportNumber() { return passportNumber; }
    public String getVin() { return vin; }
    public int getManufactureYear() { return manufactureYear; }
    public String getColor() { return color; }
}
