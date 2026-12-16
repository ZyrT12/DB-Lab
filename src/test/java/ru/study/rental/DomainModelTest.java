package ru.study.rental;

import org.junit.jupiter.api.Test;
import ru.study.rental.model.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class DomainModelTest {
    private final Branch branch = new Branch("Тестовый", "Тестовый адрес");
    private final TechnicalPassport passport = new TechnicalPassport("TEST-1", "DEMO0000000000001", 2022, "Белый");
    private final Car car = branch.addCar("Toyota", "Camry", "TEST-1", passport);
    private final Client client = new Client("Тестовый клиент", "+70000000000");
    private final LocalDate start = LocalDate.of(2026, 11, 1);

    @Test
    void branchAndCarHaveBothSidesOfRelation() {
        assertSame(branch, car.getBranch());
        assertSame(car, branch.getCars().get(0));
        assertSame(passport, car.getPassport());
    }

    @Test
    void contractConnectsClientAndCarOnBothSides() {
        RentalContract contract = client.addContract(car, start, start.plusDays(2),
                new BigDecimal("6000"), ContractStatus.BOOKED);
        assertSame(client, contract.getClient());
        assertSame(car, contract.getCar());
        assertSame(contract, client.getContracts().get(0));
        assertSame(contract, car.getContracts().get(0));
        assertEquals(new BigDecimal("6000.00"), contract.getTotalCost());
    }

    @Test
    void rejectsInvalidDatesAndCostWithoutAddingContract() {
        assertThrows(IllegalArgumentException.class, () -> client.addContract(car, start, start,
                new BigDecimal("100"), ContractStatus.BOOKED));
        assertThrows(IllegalArgumentException.class, () -> client.addContract(car, start, start.plusDays(1),
                BigDecimal.ZERO, ContractStatus.BOOKED));
        assertTrue(client.getContracts().isEmpty());
        assertTrue(car.getContracts().isEmpty());
    }

    @Test
    void transientEntitiesWithSameDataAreNotEqual() {
        Branch other = new Branch("Тестовый", "Тестовый адрес");
        assertNotEquals(branch, other);
        assertEquals(branch, branch);
        assertEquals(branch.hashCode(), other.hashCode());
    }
}
