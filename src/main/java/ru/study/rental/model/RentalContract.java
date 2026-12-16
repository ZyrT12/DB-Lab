package ru.study.rental.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "rental_contracts")
public class RentalContract extends BaseEntity {
    @Id
    @SequenceGenerator(name = "rental_contracts_ids", sequenceName = "rental_contracts_id_seq", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "rental_contracts_ids")
    private Long id;

    protected RentalContract() {}

    @Override
    public Long getId() { return id; }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_id", nullable = false)
    private Car car;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "total_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContractStatus status;

    @Version
    @Column(nullable = false)
    private long version;

    RentalContract(Client client, Car car, LocalDate startDate, LocalDate endDate,
                   BigDecimal totalCost, ContractStatus status) {
        this.client = Objects.requireNonNull(client);
        this.car = Objects.requireNonNull(car);
        this.startDate = Objects.requireNonNull(startDate);
        this.endDate = Objects.requireNonNull(endDate);
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("Дата окончания должна быть позже даты начала");
        }
        changeTotalCost(totalCost);
        this.status = Objects.requireNonNull(status);
    }

    public void changeTotalCost(BigDecimal cost) {
        Objects.requireNonNull(cost);
        if (cost.signum() <= 0) throw new IllegalArgumentException("Стоимость должна быть положительной");
        BigDecimal normalized = cost.setScale(2, RoundingMode.UNNECESSARY);
        if (normalized.precision() > 12) throw new IllegalArgumentException("Слишком большая стоимость");
        this.totalCost = normalized;
    }

    public Client getClient() { return client; }
    public Car getCar() { return car; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getTotalCost() { return totalCost; }
    public ContractStatus getStatus() { return status; }
    public long getVersion() { return version; }
}
