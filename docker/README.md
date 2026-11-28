# Локальная инфраструктура

Docker Compose поднимает PostgreSQL и Keycloak для разработки. Оба сервиса находятся в сети `au-network`.

## Запуск и остановка

```bash
# Из корня репозитория
docker compose -f docker/docker-compose.yaml up -d
docker compose -f docker/docker-compose.yaml down
docker compose -f docker/docker-compose.yaml logs -f
```

Контейнеры: `postgresql` и `keycloak-local`.

| Сервис | Образ | Порт | Комментарий |
| --- | --- | --- | --- |
| PostgreSQL | `postgres:16` | `5432` | БД `postgres`, пользователь/пароль `postgres/postgres` |
| Keycloak | `quay.io/keycloak/keycloak:23.0.6` | `8180` | Admin: `admin/admin`, realm `ma_account`, клиент `account-key` |

## Инициализация

- `postgres/init/init.sh` создаёт роли, базу `coredb`, пользователя `core`, схему `spatium` и базу `keycloak_db`. Скрипт выполняется при первом создании контейнера PostgreSQL; таблицы и последовательности затем накатывает Liquibase.
- `keycloak/import/realm-import.json` импортируется при старте (`start-dev --import-realm`). В импорте нет пользователей — создайте их в [Admin Console](http://localhost:8180/admin).

Бэкенд подключается к `coredb` как `core` (параметры можно переопределить переменными `DB_URL`, `DB_LOGIN`, `DB_PASSWORD` — см. [README бэкенда](../ma-arving/README.md)).

> У compose-файла нет именованных томов: данные живут внутри контейнеров. Удаление контейнеров приведёт к потере локальных данных.
