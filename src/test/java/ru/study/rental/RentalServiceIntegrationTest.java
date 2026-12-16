package ru.study.rental;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.study.rental.model.ContractStatus;
import ru.study.rental.service.RentalService;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

// Запускать с RUN_DB_TESTS=true и отдельной чистой/неизменённой демонстрационной БД.
@SpringBootTest(properties = {"rental.demo.enabled=false", "rental.rating.startup=false"})
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class RentalServiceIntegrationTest {
    @Autowired
    private RentalService service;

    @Test
    void demonstratesAllQueriesAndRelations() {
        service.addDemoData();
        service.addDemoData(); // повторный запуск не дублирует данные
        var summary = service.getSummary();
        assertEquals(2, summary.branches());
        assertEquals(3, summary.cars());
        assertEquals(3, summary.passports());
        assertEquals(2, summary.clients());
        assertEquals(3, summary.contracts());

        var branches = service.getBranches();
        assertEquals(2, branches.get(0).cars().size());
        assertEquals(1, branches.get(1).cars().size());
        assertNotNull(branches.get(0).cars().get(0).passport().vin());

        var contracts = service.getContracts();
        Long first = contracts.get(0).id();
        Long second = contracts.get(1).id();
        Long third = contracts.get(2).id();
        assertEquals(contracts.get(0).clientName(), contracts.get(1).clientName());
        assertEquals(contracts.get(0).registrationNumber(), contracts.get(2).registrationNumber());
        assertEquals(List.of(first, third), service.findByStatus(ContractStatus.COMPLETED));
        assertEquals(0, new BigDecimal("21000.00").compareTo(service.getCompletedRevenue("А111АА196")));
        assertEquals(List.of(first, second, third), service.findContractIds(null, null));
        assertEquals(List.of(first, second), service.findContractIds("Анна Иванова", null));
        assertEquals(List.of(second), service.findContractIds(null, ContractStatus.BOOKED));
        assertEquals(List.of(first), service.findContractIds("Анна Иванова", ContractStatus.COMPLETED));
        assertEquals(List.of(first, second, third), service.findContractIds("  ", null));
        assertTrue(service.findContractIds("Несуществующий клиент", null).isEmpty());
    }

    @Test
    @Transactional // тестовая транзакция откатится, цена в демоданных не изменится
    void changingCostIncreasesVersion() {
        service.addDemoData();
        var before = service.getContracts().get(0);
        var after = service.changeTotalCost(before.id(), before.totalCost().add(new BigDecimal("100.00")));
        assertEquals(before.version() + 1, after.version());
        assertEquals(before.totalCost().add(new BigDecimal("100.00")), after.totalCost());
    }
}
