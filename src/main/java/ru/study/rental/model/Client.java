package ru.study.rental.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "clients")
public class Client extends BaseEntity {
    @Id
    @SequenceGenerator(name = "clients_ids", sequenceName = "clients_id_seq", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "clients_ids")
    private Long id;

    protected Client() {}

    @Override
    public Long getId() { return id; }

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String phone;

    @OneToMany(mappedBy = "client", fetch = FetchType.LAZY)
    private List<RentalContract> contracts = new ArrayList<>();

    public Client(String fullName, String phone) {
        this.fullName = Objects.requireNonNull(fullName);
        this.phone = Objects.requireNonNull(phone);
    }

    // Договор одновременно связывается с клиентом и автомобилем.
    public RentalContract addContract(Car car, LocalDate startDate, LocalDate endDate,
                                      BigDecimal totalCost, ContractStatus status) {
        RentalContract contract = new RentalContract(this, car, startDate, endDate, totalCost, status);
        contracts.add(contract);
        car.addContract(contract);
        return contract;
    }

    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public List<RentalContract> getContracts() { return Collections.unmodifiableList(contracts); }
}
