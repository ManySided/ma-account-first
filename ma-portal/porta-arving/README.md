# porta-arving — веб-интерфейс Arving

Фронтенд домашней бухгалтерии на Quasar 2, Vue 3, TypeScript, Pinia и Axios. Вход через Keycloak (`keycloak-js`), данные бэкенда — только через Pinia-сторы.

## Требования

- Node.js 18 или 20, npm 9 (совместим и yarn, но в проекте используется npm).
- Запущенный бэкенд `ma-arving` (:8091) и Keycloak (:8180) — см. [корневой README](../../README.md).

## Команды

```bash
npm install       # установка зависимостей
npm run dev       # dev-сервер с hot reload, по умолчанию :9000
npm run lint      # ESLint (.js, .ts, .vue)
npm run format    # Prettier
npm run build     # production-сборка в dist/
```

Перед PR обязательно `npm run lint && npm run build`.

## Как устроено

| Путь | Роль |
| --- | --- |
| `src/boot/keycloak.js` | `login-required`, realm `ma_account`, клиент `account-key`, обновление токена каждые 6 с |
| `src/boot/axios.js` | Единый экземпляр `api` с заголовком `Authorization: Bearer ...` |
| `src/stores/*.ts` | Все запросы к API и действия `action<Verb><Object>` |
| `src/model/dto/*.ts` | Клиентские типы DTO (поддерживаются вручную) |
| `src/pages/<domain>/*Page.vue` | Экраны; маршруты — в `src/router/routes.ts` |
| `src/common/ErrorHandler.ts` | Единый показ ошибок через `Notify` |

Основные маршруты: `/` — дашборд, `/workspace/:accountId` — рабочее пространство (счета, категории, чеки, долги, импорт CSV).

## Связь с бэкендом

Базовый URL API (`http://localhost:8091`) и адрес Keycloak (`http://localhost:8180`) сейчас захардкожены в `src/boot/axios.js` и `src/boot/keycloak.js`. Не размножайте эти адреса по компонентам. Готовый UI ожидает, что в Keycloak создан пользователь с доступом к клиенту `account-key`.

Дополнительно по настройке Quasar — [официальная документация](https://v2.quasar.dev/quasar-cli-vite/quasar-config-js).
