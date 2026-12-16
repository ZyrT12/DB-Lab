# Прокат автомобилей — ДЗ 2. Redis

**Выполнила:** Зырянова Татьяна Евгеньевна  
**Тема № 11:** Прокат автомобилей

Проект расширяет ДЗ 1: PostgreSQL хранит основные данные, Redis используется для кэширования справочника филиалов, ограничения частоты создания договоров и рейтинга автомобилей по суммарной стоимости договоров.

**Стек:** Java 17, Spring Boot 3.5.7, Spring Data JPA, Hibernate, PostgreSQL 16, Redis 8.12, Flyway, Docker Compose.

## Запуск

```bash
docker compose up -d --wait
docker compose --profile app up -d --build app
docker compose exec redis redis-cli PING
```

Ожидаемый ответ Redis — `PONG`. REST API доступен на `http://localhost:8080/api`. При первом запуске пустая БД заполняется тестовыми данными.

```bash
B=http://localhost:8080/api
curl -s "$B/summary"; echo
```

## 1. Кэширование справочника филиалов

`@Cacheable` кэширует JSON DTO `BranchDirectory` на 60 секунд. `@CacheEvict` удаляет кэш при изменении адреса филиала.

```bash
docker compose exec redis redis-cli DEL 'cache:branches::all'
curl -s "$B/branches"; echo
curl -s "$B/branches"; echo
docker compose exec redis redis-cli GET 'cache:branches::all'
docker compose exec redis redis-cli TTL 'cache:branches::all'
docker compose logs --tail=80 app
```

Первый GET выполняет SELECT в PostgreSQL, второй в пределах TTL возвращает данные из Redis без SELECT. TTL — положительное число не больше 60.

```bash
curl -s -X PUT "$B/branches/1" -H 'Content-Type: application/json' \
  -d '{"address":"Екатеринбург, ул. Ленина, 12"}'; echo
docker compose exec redis redis-cli TTL 'cache:branches::all'
curl -s "$B/branches"; echo
docker compose logs --tail=80 app
```

После PUT ожидается TTL `-2`. Следующий GET снова выполняет SELECT и возвращает обновлённый адрес.

## 2. Лимит создания договоров

Не более трёх запросов в течение 60 секунд на клиента. Через `StringRedisTemplate` атомарно выполняются `SET NX EX` и `INCR`. При превышении лимита возвращается HTTP 429 до записи договора в PostgreSQL.

```bash
docker compose exec redis redis-cli DEL rate:contracts:client:1
curl -s "$B/summary"; echo
for i in 1 2 3 4; do
  curl -s -w '\nHTTP %{http_code}\n' -X POST "$B/contracts" \
    -H 'Content-Type: application/json' \
    -d "{\"clientId\":1,\"carId\":1,\"startDate\":\"2027-01-0${i}\",\"endDate\":\"2027-01-0$((i+1))\",\"totalCost\":1000}"
done
docker compose exec redis redis-cli GET rate:contracts:client:1
docker compose exec redis redis-cli TTL rate:contracts:client:1
curl -s "$B/summary"; echo
```

Ожидаемые HTTP-коды: 201, 201, 201, 429. Значение счётчика — 4, TTL — не больше 60 секунд. В PostgreSQL добавляются только три договора.

## 3. Рейтинг автомобилей (Sorted Set)

Баллы — суммарная стоимость договоров каждого автомобиля. При изменении договоров и запуске приложения рейтинг строится из PostgreSQL с помощью `ZADD`. Redis хранит ID и баллы, названия автомобилей берутся из PostgreSQL.

```bash
curl -s "$B/rating/cars/top?limit=3"; echo
curl -s "$B/rating/cars/1/rank"; echo
docker compose exec redis redis-cli ZREVRANGE rating:cars:contract-cost 0 -1 WITHSCORES
docker compose exec redis redis-cli ZREVRANK rating:cars:contract-cost 1
```

На чистой БД: Toyota Camry — 21000, Kia Rio — 6000, Hyundai Solaris — 0. После выполнения раздела 2 сумма Toyota Camry увеличивается до 24000. Место в REST отсчитывается с 1, в Redis — с 0.

Проверка обновления рейтинга:

```bash
curl -s -X PUT "$B/contracts/1/cost" -H 'Content-Type: application/json' \
  -d '{"totalCost":9500}'; echo
curl -s "$B/rating/cars/1/rank"; echo
```

Проверка восстановления:

```bash
docker compose exec redis redis-cli DEL rating:cars:contract-cost
curl -s "$B/rating/cars/top?limit=3"; echo
docker compose restart app
```

После запуска приложения:

```bash
curl -s "$B/rating/cars/top?limit=3"; echo
```

После удаления ключа рейтинг пуст, после перезапуска восстанавливается из PostgreSQL с прежними баллами.

## Таблица самопроверки

| Пункт задания | Класс / метод |
|---|---|
| 1. Подключение Redis | `compose.yaml`, `application.properties`, `pom.xml` |
| 2. Кэш с TTL и DTO | `CacheConfig.cacheManager()`, `BranchCatalogService.getDirectory()` |
| 2. Инвалидация | `BranchCatalogService.updateAddress()` |
| 3. Лимит и HTTP 429 | `ContractRateLimiter.tryAcquire()`, `RentalController.create()`, `ApiErrors.limit()` |
| 4. Обновление и восстановление рейтинга | `CarRatingService.rebuild()`, `CarRatingService.onContractsChanged()`, `RatingStartup.run()` |
| 4. Топ-N и место | `CarRatingService.top()`, `CarRatingService.position()` |
| 5. REST-демонстрация | `RentalController`, команды проверки в README |

## Остановка

```bash
docker compose down
```
