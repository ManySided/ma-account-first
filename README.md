# Arving — домашняя бухгалтерия

[![Backend tests](https://github.com/ManySided/ma-account-first/actions/workflows/backend-tests.yml/badge.svg)](https://github.com/ManySided/ma-account-first/actions/workflows/backend-tests.yml)
![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-6DB33F?logo=springboot&logoColor=white)
![Vue 3](https://img.shields.io/badge/Vue-3-4FC08D?logo=vuedotjs&logoColor=white)

Личный проект учёта трат и поступлений: счета, чеки, операции, категории, теги и долги. Это вторая версия — структура базы перенесена из старого проекта почти целиком, функциональность пока реализована частично. Унаследованные имена колонок (латиницей, но по-русски: `ofu`, `moving_in_ofu`, `nazvanie_kategorii`, `is_aktivno`) сохранены намеренно: это контракт с существующими данными.

## Состав репозитория

| Модуль | Роль | Стек |
| --- | --- | --- |
| [`ma-arving`](ma-arving/README.md) | REST API | Java 21, Spring Boot 3.2.3, JPA/Hibernate, Liquibase, PostgreSQL, Keycloak JWT, MapStruct |
| [`ma-portal/porta-arving`](ma-portal/porta-arving/README.md) | Веб-интерфейс | Quasar 2, Vue 3, TypeScript, Pinia, Axios, keycloak-js |
| [`ma-import`](ma-import/README.md) | Архивная утилита импорта | Java 17, Jackson; не часть основного потока |
| [`docker`](docker/README.md) | Локальная инфраструктура | PostgreSQL 16, Keycloak 23, Docker Compose |

## Архитектура

```mermaid
flowchart LR
    UI["Браузер<br/>Quasar :9000"] -->|"JWT + JSON"| API["ma-arving :8091"]
    UI -->|"вход"| KC["Keycloak :8180"]
    API -->|"проверка JWK"| KC
    API -->|"JPA / Liquibase"| DB[("PostgreSQL :5432<br/>coredb / spatium")]
```

Фронт ходит в API только через Pinia-сторы; бэк последовательно `Controller → Service → Repository`, на границе — DTO. Владелец данных определяется из JWT (поле `sub`), доступ к счёту проверяется в сервисе.

## Быстрый старт

Понадобятся Docker с Compose, JDK 21 и Node.js 18+ с npm.

```bash
# 1. PostgreSQL и Keycloak
docker compose -f docker/docker-compose.yaml up -d

# 2. Бэкенд
mvn -f ma-arving/pom.xml spring-boot:run

# 3. Фронтенд (в отдельном терминале)
cd ma-portal/porta-arving
npm install
npm run dev
```

| Сервис | Адрес | Комментарий |
| --- | --- | --- |
| Фронтенд | http://localhost:9000 | Quasar dev-сервер |
| Бэкенд | http://localhost:8091 | REST API, префикс `/api/service/...` |
| Keycloak | http://localhost:8180 | realm `ma_account`, клиент `account-key`, admin/admin |
| PostgreSQL | localhost:5432 | БД `coredb`, пользователь `core`, схема `spatium` |

> В импортированном realm нет пользователей. Перед входом создайте пользователя в Admin Console (`http://localhost:8180/admin`) и задайте ему пароль.

## Проверки

```bash
mvn -f ma-arving/pom.xml -DskipTests package             # сборка бэкенда
mvn -f ma-arving/pom.xml test                             # тесты; нужен Docker (Testcontainers)
cd ma-portal/porta-arving && npm run lint && npm run build # линтер и production-сборка UI
```

Pull request в `main` автоматически прогоняет бэкенд-тесты через [`.github/workflows/backend-tests.yml`](.github/workflows/backend-tests.yml): JDK 21, Docker/Testcontainers, `mvn test`. Проверка `backend-tests` обязательна для мержа, прямые push в `main` запрещены.

## Работа с данными

- Схема `spatium` создаётся скриптом `docker/postgres/init/init.sh`; структуру меняет только Liquibase (`db.changelog-master.yaml`), `ddl-auto: none`.
- Деньги — только `BigDecimal`; баланс счёта обновляется сервисом в транзакции.
- Унаследованные имена таблиц и колонок не переименовываются.
- Тесты поднимают отдельный PostgreSQL через Testcontainers и накатывают схему из `src/test/resources/db/init.sql`.

Подробности по каждому модулю — в их README выше. Внутренние справочники (API, схема БД, правила разработки) ведутся локально и в репозиторий не публикуются.

## Известные ограничения

- Нет сервиса и UI для `remittance` (переводы), `unit_goods`, `goods_nomenclature`, `goods` и `purchase` — entity/repository есть.
- Адреса бэкенда и Keycloak, а также локальные секреты БД прописаны дефолтами в конфигурации; для не-local окружения нужны переменные окружения и вынос URL из boot-файлов фронтенда.
