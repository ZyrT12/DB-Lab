package ru.study.rental.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "branches")
public class Branch extends BaseEntity {
    @Id
    @SequenceGenerator(name = "branches_ids", sequenceName = "branches_id_seq", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "branches_ids")
    private Long id;

    protected Branch() {}

    @Override
    public Long getId() { return id; }

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String address;

    @OneToMany(mappedBy = "branch", fetch = FetchType.LAZY)
    private List<Car> cars = new ArrayList<>();

    public Branch(String name, String address) {
        this.name = Objects.requireNonNull(name);
        this.address = Objects.requireNonNull(address);
    }

    // Синхронизация обеих сторон связи 1:N при создании автомобиля.
    public Car addCar(String brand, String model, String registrationNumber,
                      TechnicalPassport passport) {
        Car car = new Car(this, brand, model, registrationNumber, passport);
        cars.add(car);
        return car;
    }

    public String getName() { return name; }
    public String getAddress() { return address; }
    public List<Car> getCars() { return Collections.unmodifiableList(cars); }
}
