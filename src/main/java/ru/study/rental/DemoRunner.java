package ru.study.rental;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ru.study.rental.dto.ContractDto;
import ru.study.rental.model.ContractStatus;
import ru.study.rental.service.RentalService;

import java.math.BigDecimal;
import java.util.Arrays;

@Component
@org.springframework.core.annotation.Order(0)
@ConditionalOnProperty(name = "rental.demo.enabled", havingValue = "true", matchIfMissing = true)
public class DemoRunner implements CommandLineRunner {
    private final RentalService service;

    public DemoRunner(RentalService service) { this.service = service; }

    @Override
    public void run(String... args) {
        service.addDemoData();
        var summary = service.getSummary();
        System.out.println("\n=== ПРОКАТ АВТОМОБИЛЕЙ ===");
        System.out.printf("Филиалы: %d; автомобили: %d; паспорта: %d; клиенты: %d; договоры: %d%n",
                summary.branches(), summary.cars(), summary.passports(), summary.clients(), summary.contracts());

        System.out.println("\n--- 1:N и 1:1: филиалы, автомобили, технические паспорта (JPQL) ---");
        for (var branch : service.getBranches()) {
            System.out.printf("%s (%s)%n", branch.name(), branch.address());
            for (var car : branch.cars()) {
                var passport = car.passport();
                System.out.printf("  %s %s [%s] | ПТС %s, VIN %s, %d г., %s%n",
                        car.brand(), car.model(), car.registrationNumber(), passport.passportNumber(),
                        passport.vin(), passport.manufactureYear(), passport.color());
            }
        }

        System.out.println("\n--- N:M: клиент и автомобиль через договор (JPQL) ---");
        var allContracts = service.getContracts();
        for (var contract : allContracts) {
            System.out.printf("Договор №%d: %s — %s [%s], %s — %s, %s руб., %s, version=%d%n",
                    contract.id(), contract.clientName(), contract.carName(), contract.registrationNumber(),
                    contract.startDate(), contract.endDate(), contract.totalCost().toPlainString(),
                    contract.status(), contract.version());
        }

        System.out.println("\n--- Запросы ---");
        System.out.println("Derived query, завершённые договоры: " + service.findByStatus(ContractStatus.COMPLETED));
        System.out.println("Native SQL, выручка Toyota Camry: " + service.getCompletedRevenue("А111АА196").toPlainString() + " руб.");

        System.out.println("\n--- Criteria API: четыре комбинации фильтров ---");
        System.out.println("Все договоры: " + service.findContractIds(null, null));
        System.out.println("Договоры Анны: " + service.findContractIds("Анна Иванова", null));
        System.out.println("Забронированные: " + service.findContractIds(null, ContractStatus.BOOKED));
        System.out.println("Завершённые договоры Анны: " + service.findContractIds("Анна Иванова", ContractStatus.COMPLETED));

        if (Arrays.asList(args).contains("--demo-update") && !allContracts.isEmpty()) {
            ContractDto before = allContracts.get(0);
            ContractDto after = service.changeTotalCost(before.id(), before.totalCost().add(new BigDecimal("100.00")));
            System.out.printf("%n--- @Version: договор №%d, стоимость %s -> %s, версия %d -> %d ---%n",
                    before.id(), before.totalCost(), after.totalCost(), before.version(), after.version());
        }
    }
}
