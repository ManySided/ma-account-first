# ma-arving — бэкенд Arving

REST API домашней бухгалтерии. Java 21, Spring Boot 3.2.3, Spring Data JPA/Hibernate, Liquibase, PostgreSQL 16, Keycloak JWT, MapStruct, Lombok.

## Запуск

```bash
# PostgreSQL и Keycloak (из корня репозитория)
docker compose -f docker/docker-compose.yaml up -d

# Бэкенд
mvn -f ma-arving/pom.xml spring-boot:run
```

Сервис слушает `http://localhost:8091`. База: `jdbc:postgresql://localhost:5432/coredb`, схема `spatium`.

## Конфигурация

Значения из [`src/main/resources/application.yaml`](src/main/resources/application.yaml); почти все можно переопределить переменными окружения:

| Переменная | Значение по умолчанию | Назначение |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/coredb` | JDBC URL |
| `DB_LOGIN` | `core` | Пользователь БД |
| `DB_PASSWORD` | локальный пароль | Пароль БД |
| `URI_SECURITY` | `http://localhost:8180/realms/ma_account` | Issuer JWT |
| `URI_JWK` | `http://localhost:8180/realms/ma_account/protocol/openid-connect/certs` | Адрес публичных ключей |
| `server.port` | `8091` | Порт приложения (только в yaml) |

`spring.jpa.hibernate.ddl-auto: none` — Hibernate не меняет схему; все изменения делает Liquibase из `src/main/resources/db/changelog/db.changelog-master.yaml`.

## Структура

Пакет `ru.make.account.core.arving`:

| Пакет | Ответственность |
| --- | --- |
| `web/controller` | Тонкие REST-контроллеры, префикс `/api/service/...` |
| `web/dto`, `web/mapper` | DTO и маппинг MapStruct |
| `service` | Бизнес-логика, `@Transactional`, проверка доступа к счёту |
| `repository`, `model` | JPA-репозитории, entity и сгенерированный метамодель |
| `security/SecurityHandler` | `sub` из JWT → UUID пользователя |
| `exception` | `@ControllerAdvice`: ошибки → HTTP 400 с `{timestamp, error}` |
| `util` | `CollUtils`, `SearchUtils` |

Пример: `POST /api/service/ticket` за одну транзакцию создаёт чек (`moving_in_ofu`), операции (`operations`), теги и пересчитывает баланс через `AccountService.addSum(...)`.

## API

| Группа | Основные эндпоинты |
| --- | --- |
| Счета | `/api/service/account/getAccounts`, `getAccountById`, `POST/PUT/DELETE /api/service/account` |
| Категории и справочники | `/api/service/category/*`, `/api/service/dict/currency/*` |
| Чеки и операции | `/api/service/ticket`, `/api/service/ticket/filter`, `/api/service/ticket/operation`, `/api/service/operation/*`, `/api/service/tag/all` |
| Долги | `/api/service/debt`, `/api/service/debt/operation`, `/api/service/debt/close` |
| Импорт CSV | `/api/service/upload/prepareDataModel`, `/api/service/upload/importDataModel` |
| Прочее | `/api/public/info`, `/api/user/currentUser` |

Все вызовы, кроме `/`, требуют JWT Keycloak. Владелец данных берётся из токена, а не из тела запроса.

## База данных и миграции

Схема `spatium` создаётся в `docker/postgres/init/init.sh`. Таблицы сохраняют унаследованные имена (`ofu`, `moving_in_ofu`, `product_category`, `debt`, `remittance` и др.). Новое изменение — обязательно новый changeset `db.changelog-NN-*.sql` с подключением в master; уже применённые changeset-ы не редактируются. `NOT NULL` без backfill на непустой таблице недопустим.

## Сборка и тесты

```bash
mvn -f ma-arving/pom.xml -DskipTests package
mvn -f ma-arving/pom.xml test
```

Тесты используют `src/test/resources/application.yaml` с `jdbc:tc:postgresql:16:///test?TC_INITSCRIPT=db/init.sql` и поднимают контейнер через Testcontainers (версия 1.21.4), поэтому Docker обязателен. На CI тесты запускаются при каждом PR в `main`; пользователь, от имени которого выполняются тесты локально, должен иметь доступ к `/var/run/docker.sock`.

## Правила разработки

1. Деньги — только `BigDecimal`, изменение баланса — через `AccountService.addSum(...)` в транзакции.
2. Каждый account-scoped метод сервиса вызывает `accountService.checkAccessToAccount(accountId)`; пользователь — из `SecurityHandler.getUserId()`.
3. Наружу отдаются DTO, не JPA-сущности (исключение — унаследованный `TicketFilterDto`).
4. Унаследованные имена БД не переименовываются: Java-поля читаемые, привязка через `@Column(name = ...)`.
