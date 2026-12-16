# Прокат автомобилей — ДЗ 1

**Выполнила:** Зырянова Татьяна Евгеньевна  
**Тема № 11:** Прокат автомобилей  
**Дисциплина:** базы данных (Spring Boot + Hibernate + PostgreSQL)

Учебное консольное приложение для учёта филиалов, автомобилей, технических паспортов, клиентов и договоров проката. При запуске приложение создаёт демонстрационные данные (если база пуста), выполняет запросы и выводит результаты в консоль. Демонстрация реализована в классе `DemoRunner`.

## Стек

Java 17, Spring Boot 3.5.7, Spring Data JPA, Hibernate, PostgreSQL 16, Flyway, Maven, Docker Compose, JUnit 5.

## Запуск

### Вариант 1. Docker 

Нужен запущенный Docker Desktop (или Docker Engine с Compose). JDK и Maven отдельно устанавливать не требуется. Из корня проекта:

```bash
docker compose up -d --wait db
docker compose --profile demo run --rm --build app
```

При первом запуске Docker загрузит образы и Maven-зависимости. Приложение выполнит демонстрацию и завершится, PostgreSQL останется запущенным. Последующие запуски не дублируют данные.

### Вариант 2. Maven / IntelliJ IDEA

Нужны JDK 17 или новее, Maven и Docker Compose. Из корня проекта:

```bash
docker compose up -d --wait db
mvn clean package
java -jar target/car-rental-1.0.0.jar
```

В IntelliJ IDEA: открыть папку проекта или `pom.xml` как Maven-проект, выбрать JDK 17+, дождаться загрузки зависимостей, запустить PostgreSQL первой командой и выполнить `RentalApplication.main()`.

Параметры локальной БД: `localhost:55433`, база `car_rental`, пользователь `student`, пароль `student`. Настройки приложения находятся в `application.properties`; для контейнера адрес базы переопределяется в Compose. Пароль предназначен только для локального учебного окружения.

Остановка БД с сохранением данных:

```bash
docker compose stop
```

Полный сброс **удаляет все данные базы**:

```bash
docker compose down -v
docker compose up -d --wait db
```

## Модель данных

```mermaid
erDiagram
    BRANCHES ||--o{ CARS : contains
    TECHNICAL_PASSPORTS ||--o| CARS : identifies
    CLIENTS ||--o{ RENTAL_CONTRACTS : signs
    CARS ||--o{ RENTAL_CONTRACTS : rented_under
    BRANCHES {
        bigint id PK
        varchar name UK
        varchar address
    }
    CARS {
        bigint id PK
        varchar brand
        varchar model
        varchar registration_number UK
        bigint branch_id FK
        bigint passport_id FK, UK
    }
    TECHNICAL_PASSPORTS {
        bigint id PK
        varchar passport_number UK
        varchar vin UK
        int manufacture_year
        varchar color
    }
    CLIENTS {
        bigint id PK
        varchar full_name
        varchar phone UK
    }
    RENTAL_CONTRACTS {
        bigint id PK
        bigint client_id FK
        bigint car_id FK
        date start_date
        date end_date
        numeric total_cost
        varchar status
        bigint version
    }
```

- **1:N.** `Branch.cars` — обратная сторона (`mappedBy = "branch"`), `Car.branch` — владеющая (`@JoinColumn(name = "branch_id")`).
- **N:M.** `Client` и `Car` связаны через `RentalContract`: две связи `@ManyToOne`, собственные атрибуты договора — даты, стоимость, статус. Один и тот же клиент может арендовать одну машину повторно в другие даты; уникальность пары клиент–автомобиль не устанавливается.
- **1:1.** `Car.passport` — владеющая сторона с обязательным уникальным внешним ключом `passport_id`. Паспорт создаётся вместе с автомобилем через каскад. Модель не допускает автомобиль без паспорта или общий паспорт у двух автомобилей; прямой SQL технически может создать неиспользуемый паспорт, приложение этого не делает.


## Демонстрационные данные

| Филиал | Автомобили |
|---|---|
| Центральный | Toyota Camry (А111АА196), Kia Rio (В222ВВ196) |
| Уралмаш | Hyundai Solaris (С333СС196) |

| Договор | Клиент | Автомобиль | Период | Стоимость, ₽ | Статус |
|---|---|---|---|---:|---|
| 1 | Анна Иванова | Toyota Camry | 01–04.11.2026 | 9 000 | COMPLETED |
| 2 | Анна Иванова | Kia Rio | 20–22.12.2026 | 6 000 | BOOKED |
| 3 | Иван Петров | Toyota Camry | 08–12.11.2026 | 12 000 | COMPLETED |

У Анны два разных автомобиля, Toyota Camry встречается в договорах двух клиентов. Hyundai показывает, что автомобиль может ещё не иметь договоров. У всех трёх автомобилей разные паспорта.

## Проверка обязательного задания

| Пункт | Класс / метод | Что проверить при запуске |
|---|---|---|
| Пять сущностей | `model/Branch`, `Car`, `TechnicalPassport`, `Client`, `RentalContract` | 2 филиала, 3 машины, 3 паспорта, 2 клиента, 3 договора |
| Двусторонняя 1:N | `Branch.cars`, `Car.branch`, `Branch.addCar` | Два автомобиля у центрального филиала, один у Уралмаша |
| N:M через сущность | `RentalContract.client`, `.car`, `.startDate`, `.endDate`, `.totalCost` | Анна арендует Toyota и Kia; Toyota арендуют Анна и Иван |
| 1:1 | `Car.passport`; `V1__car_rental.sql` | Для каждого авто выводится ПТС и VIN, внешний ключ уникальный |
| JpaRepository | Пять интерфейсов в `repository/` | Все пять используются в `RentalService.getSummary`; четыре также при сохранении; паспорта сохраняются каскадно |
| Derived query | `RentalContractRepository.findByStatusOrderByIdAsc` | Завершённые договоры: `[1, 3]` |
| Native SQL | `RentalContractRepository.sumCompletedCostByCar` | Выручка Toyota: 21 000 ₽ |
| JPQL | `BranchRepository.findWithCarsAndPassports`, `RentalContractRepository.findAllWithClientAndCar` | Вывод филиалов, автомобилей, паспортов и договоров |
| Транзакции | `RentalService.addDemoData`, `getBranches`, `getContracts`, `changeTotalCost` и другие | Запись и чтение выполняются в сервисе |
| Criteria API | `RentalService.findContractIds` | Условия по имени клиента и статусу добавляются только при наличии значения |
| Демонстрация | `DemoRunner.run` | Все результаты в консоли |

### Ожидаемые результаты на новой базе

```text
Филиалы: 2; автомобили: 3; паспорта: 3; клиенты: 2; договоры: 3
...
Derived query, завершённые договоры: [1, 3]
Native SQL, выручка Toyota Camry: 21000.00 руб.

--- Criteria API: четыре комбинации фильтров ---
Все договоры: [1, 2, 3]
Договоры Анны: [1, 2]
Забронированные: [2]
Завершённые договоры Анны: [1]
```

После изменения данных идентификаторы, суммы и результаты могут отличаться.

## Задание со звёздочкой

| Пункт | Реализация |
|---|---|
| Явный LAZY | Все связи объявлены с `fetch = FetchType.LAZY` |
| Загрузка необходимых связей | JPQL `join fetch` в `BranchRepository` и `RentalContractRepository`; `@EntityGraph` в `RentalContractRepository.findById` |
| Точечные каскады | `Car.passport`: `PERSIST`, `MERGE`; без `CascadeType.ALL` |
| Композиция / orphanRemoval | `Car.passport`: `orphanRemoval = true`; `Car.replacePassport` заменяет зависимый паспорт |
| Синхронизация сторон | `Branch.addCar`, `Client.addContract`, `Car.addContract` |
| SEQUENCE | Пять отдельных `@SequenceGenerator` и пять последовательностей в Flyway |
| Оптимистическая блокировка | `RentalContract.version` с `@Version`, метод `RentalService.changeTotalCost` |
| equals/hashCode | `BaseEntity`: тип сущности (с учётом Hibernate proxy) + ненулевой id; хеш стабилен после выдачи id |
| DTO | `BranchDto`, `ContractDto`, `DatabaseSummary`; сервис не отдаёт сущности в `DemoRunner` |
| Open-in-view | `spring.jpa.open-in-view=false` |
| Транзакции чтения | `@Transactional(readOnly = true)` на методах чтения |
| Flyway | `V1__car_rental.sql`; Hibernate проверяет схему через `ddl-auto=validate` |
| Таблица самопроверки | Этот README |

Дополнительно можно показать увеличение версии договора (команда изменит стоимость первого договора на 100 ₽):

```bash
docker compose --profile demo run --rm --build app --demo-update
```

Или при локальном запуске:

```bash
java -jar target/car-rental-1.0.0.jar --demo-update
```

Ожидаемо при первом изменении стоимость меняется с `9000.00` на `9100.00`, версия — с `0` на `1`. При последующем запуске без флага выводится сохранённая новая стоимость. Для проверки исходных ожидаемых результатов можно сбросить учебную БД. Изменение версии иллюстрирует механизм оптимистической блокировки Hibernate; это не нагрузочный тест параллельных транзакций.

## Тесты

Модульные тесты `DomainModelTest` проверяют связь филиала и автомобиля, создание договора с обеих сторон, валидацию и равенство несохранённых объектов. Запуск без БД:

```bash
mvn test
```

Интеграционные тесты `RentalServiceIntegrationTest` проверяют Flyway / Hibernate, демоданные, все типы запросов и увеличение версии. Они отключены по умолчанию, чтобы сборка могла работать без базы. Для запуска на новой или неизменённой учебной БД:

```bash
docker compose up -d --wait db
RUN_DB_TESTS=true mvn test
```

Для Windows PowerShell:

```powershell
$env:RUN_DB_TESTS = "true"
mvn test
Remove-Item Env:RUN_DB_TESTS
```

## Структура проекта

```text
car-rental/
├── compose.yaml
├── Dockerfile
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/ru/study/rental/
    │   │   ├── RentalApplication.java
    │   │   ├── DemoRunner.java
    │   │   ├── model/
    │   │   ├── repository/
    │   │   ├── service/
    │   │   └── dto/
    │   └── resources/
    │       ├── application.properties
    │       └── db/migration/V1__car_rental.sql
    └── test/java/ru/study/rental/
```

## Проверка таблиц PostgreSQL

```bash
docker compose exec db psql -U student -d car_rental
```

В консоли psql:

```sql
\dt
select * from branches;
select * from cars;
select * from technical_passports;
select * from clients;
select * from rental_contracts;
\q
```
