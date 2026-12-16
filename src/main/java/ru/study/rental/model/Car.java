package ru.study.rental.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "cars")
public class Car extends BaseEntity {
    @Id
    @SequenceGenerator(name = "cars_ids", sequenceName = "cars_id_seq", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "cars_ids")
    private Long id;

    protected Car() {}

    @Override
    public Long getId() { return id; }

    @Column(nullable = false)
    private String brand;

    @Column(nullable = false)
    private String model;

    @Column(name = "registration_number", nullable = false, unique = true)
    private String registrationNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @OneToOne(fetch = FetchType.LAZY, optional = false,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
    @JoinColumn(name = "passport_id", nullable = false, unique = true)
    private TechnicalPassport passport;

    @OneToMany(mappedBy = "car", fetch = FetchType.LAZY)
    private List<RentalContract> contracts = new ArrayList<>();

    Car(Branch branch, String brand, String model, String registrationNumber,
        TechnicalPassport passport) {
        this.branch = Objects.requireNonNull(branch);
        this.brand = Objects.requireNonNull(brand);
        this.model = Objects.requireNonNull(model);
        this.registrationNumber = Objects.requireNonNull(registrationNumber);
        this.passport = Objects.requireNonNull(passport);
    }

    void addContract(RentalContract contract) { contracts.add(contract); }

    // Замена паспорта: старый паспорт удалится через orphanRemoval.
    public void replacePassport(TechnicalPassport passport) {
        this.passport = Objects.requireNonNull(passport);
    }

    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public String getRegistrationNumber() { return registrationNumber; }
    public Branch getBranch() { return branch; }
    public TechnicalPassport getPassport() { return passport; }
    public List<RentalContract> getContracts() { return Collections.unmodifiableList(contracts); }
}
