package ru.study.rental.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import ru.study.rental.dto.ContractRequest;
import ru.study.rental.redis.ContractsChanged;
import ru.study.rental.web.NotFoundException;
import org.springframework.transaction.annotation.Transactional;
import ru.study.rental.dto.BranchDto;
import ru.study.rental.dto.ContractDto;
import ru.study.rental.dto.DatabaseSummary;
import ru.study.rental.model.*;
import ru.study.rental.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class RentalService {
    private final BranchRepository branches;
    private final CarRepository cars;
    private final TechnicalPassportRepository passports;
    private final ClientRepository clients;
    private final RentalContractRepository contracts;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;

    public RentalService(BranchRepository branches, CarRepository cars,
                         TechnicalPassportRepository passports, ClientRepository clients,
                         RentalContractRepository contracts, EntityManager entityManager, ApplicationEventPublisher events) {
        this.branches = branches;
        this.cars = cars;
        this.passports = passports;
        this.clients = clients;
        this.contracts = contracts;
        this.entityManager = entityManager;
        this.events = events;
    }

    @Transactional
    public void addDemoData() {
        if (branches.count() > 0) return;

        Branch center = branches.save(new Branch("Центральный", "Екатеринбург, ул. Ленина, 10"));
        Branch north = branches.save(new Branch("Уралмаш", "Екатеринбург, ул. Победы, 15"));

        // Паспорта сохраняются каскадно при сохранении автомобилей.
        Car toyota = cars.save(center.addCar("Toyota", "Camry", "А111АА196",
                new TechnicalPassport("66ТТ000001", "DEMO0000000000001", 2022, "Белый")));
        Car kia = cars.save(center.addCar("Kia", "Rio", "В222ВВ196",
                new TechnicalPassport("66ТТ000002", "DEMO0000000000002", 2021, "Синий")));
        cars.save(north.addCar("Hyundai", "Solaris", "С333СС196",
                new TechnicalPassport("66ТТ000003", "DEMO0000000000003", 2023, "Серый")));

        Client anna = clients.save(new Client("Анна Иванова", "+70000000001"));
        Client ivan = clients.save(new Client("Иван Петров", "+70000000002"));

        contracts.save(anna.addContract(toyota, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4),
                new BigDecimal("9000.00"), ContractStatus.COMPLETED));
        contracts.save(anna.addContract(kia, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 22),
                new BigDecimal("6000.00"), ContractStatus.BOOKED));
        contracts.save(ivan.addContract(toyota, LocalDate.of(2026, 11, 8), LocalDate.of(2026, 11, 12),
                new BigDecimal("12000.00"), ContractStatus.COMPLETED));
    }

    @Transactional(readOnly = true)
    public DatabaseSummary getSummary() {
        return new DatabaseSummary(branches.count(), cars.count(), passports.count(), clients.count(), contracts.count());
    }

    @Transactional(readOnly = true)
    public List<BranchDto> getBranches() {
        return branches.findWithCarsAndPassports().stream().map(branch -> {
            var carDtos = branch.getCars().stream().sorted(java.util.Comparator.comparing(Car::getId))
                    .map(car -> {
                        TechnicalPassport passport = car.getPassport();
                        return new BranchDto.CarDto(car.getId(), car.getBrand(), car.getModel(),
                                car.getRegistrationNumber(), new BranchDto.PassportDto(passport.getPassportNumber(),
                                passport.getVin(), passport.getManufactureYear(), passport.getColor()));
                    }).toList();
            return new BranchDto(branch.getId(), branch.getName(), branch.getAddress(), carDtos);
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<ContractDto> getContracts() {
        return contracts.findAllWithClientAndCar().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<Long> findByStatus(ContractStatus status) {
        return contracts.findByStatusOrderByIdAsc(status).stream().map(RentalContract::getId).toList();
    }

    @Transactional(readOnly = true)
    public BigDecimal getCompletedRevenue(String registrationNumber) {
        return contracts.sumCompletedCostByCar(registrationNumber);
    }

    // Criteria API: каждое условие добавляется только при заполненном фильтре.
    @Transactional(readOnly = true)
    public List<Long> findContractIds(String clientName, ContractStatus status) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = builder.createQuery(Long.class);
        Root<RentalContract> contract = query.from(RentalContract.class);
        List<Predicate> filters = new ArrayList<>();

        if (clientName != null && !clientName.isBlank()) {
            filters.add(builder.equal(contract.get("client").get("fullName"), clientName.trim()));
        }
        if (status != null) {
            filters.add(builder.equal(contract.get("status"), status));
        }

        query.select(contract.<Long>get("id"));
        if (!filters.isEmpty()) query.where(filters.toArray(Predicate[]::new));
        query.orderBy(builder.asc(contract.get("id")));
        return entityManager.createQuery(query).getResultList();
    }

    // При изменении Hibernate проверяет @Version и увеличивает её при flush.
    @Transactional
    public ContractDto changeTotalCost(Long contractId, BigDecimal cost) {
        RentalContract contract = contracts.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Договор не найден: " + contractId));
        contract.changeTotalCost(cost);
        entityManager.flush();
        events.publishEvent(new ContractsChanged());
        return toDto(contract);
    }

    @Transactional
    public ContractDto createContract(ContractRequest request) {
        Client client = clients.findById(request.clientId())
                .orElseThrow(() -> new NotFoundException("Клиент не найден: " + request.clientId()));
        Car car = cars.findById(request.carId())
                .orElseThrow(() -> new NotFoundException("Автомобиль не найден: " + request.carId()));
        RentalContract contract = contracts.saveAndFlush(client.addContract(car, request.startDate(),
                request.endDate(), request.totalCost(), ContractStatus.BOOKED));
        events.publishEvent(new ContractsChanged());
        return toDto(contract);
    }

    private ContractDto toDto(RentalContract contract) {
        return new ContractDto(contract.getId(), contract.getClient().getFullName(),
                contract.getCar().getBrand() + " " + contract.getCar().getModel(),
                contract.getCar().getRegistrationNumber(), contract.getStartDate(), contract.getEndDate(),
                contract.getTotalCost(), contract.getStatus(), contract.getVersion());
    }
}
