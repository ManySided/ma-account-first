# Аудит безопасности ARV-19122026

Дата первичного аудита: 2026-12-19. Исправления: 2026-12-26, 2026-12-27. Ветка: `feature/ARV-19122026` (база — `main`, `a941a7c`).
Объект: бэкенд `ma-arving` и фронтенд `ma-portal/porta-arving`.

Метод: ручной статический аудит исходников, конфигураций Spring/Keycloak/Docker и клиентского кода; поиск по паттернам (SQL, exception handling, доступ, токены, XSS, загрузка файлов); проверка зависимостей. Первичный аудит был read-only; затем по запросу пользователя исправлены 18 пунктов (отмечены «✅ исправлено»).

## Сводка

| ID | Серьёзность | Направление | Проблема | Статус |
| --- | --- | --- | --- | --- |
| B-01 | Критическая | Бэк | Spring Data REST открывает все репозитории напрямую, минуя проверки владельца | ✅ исправлено |
| B-02 | Высокая | Бэк | Неограниченный период отчёта → DoS (миллионы периодов) | открыто |
| B-03 | Высокая | Бэк | `@Valid` отсутствует на большинстве endpoint-ов, аннотации DTO не работают | ✅ исправлено |
| B-04 | Высокая | Бэк | Массовое присваивание в `updateAccount`: клиент меняет баланс и флаг удаления | открыто |
| B-05 | Высокая | Бэк | IDOR в `updateOperationOfTicket`: `ticketId`/категория/теги берутся из тела | ✅ исправлено |
| B-06 | Высокая | Бэк | Теги: нет проверки доступа, `id` из тела вызывает merge чужой строки | ✅ исправлено |
| B-07 | Критическая | Бэк | `saveCategory`: нет проверки владельца при создании, `accountId`/`parent` из тела | ✅ исправлено |
| B-08 | Средняя | Бэк | Ошибки логируются частично; сообщения утекают наружу; `printStackTrace()` | ✅ исправлено |
| B-09 | Средняя | Бэк | JWT: нет проверки `aud`/`azp`, нет scoped-авторизации | открыто |
| B-10 | Средняя | Бэк/Фронт | CORS `@CrossOrigin` без списка origins, нет явного stateless/CSRF | открыто |
| B-11 | Средняя | Инфра | Пароли и admin/admin захардкожены в репозитории | открыто |
| B-12 | Средняя | Бэк | CSV-импорт: нет валидации строк/размера/типа, ошибки проглатываются | открыто |
| B-13 | Низкая | Бэк | LIKE-шаблон из ввода (`%`, `_`) не экранируется | ✅ исправлено |
| B-14 | Низкая | Бэк | Нет ограничения частоты запросов к тяжёлым endpoint-ам | открыто |
| B-15 | Высокая | Бэк | IDOR-запись через `OperationDto.id` при создании чека (merge чужой операции) | ✅ исправлено |
| B-16 | Средняя | Бэк | Гонка lost update при изменении `current_state` | ✅ исправлено |
| B-17 | Средняя | Бэк | Отрицательные суммы операций увеличивают баланс | ✅ исправлено |
| B-18 | Средняя | Инфра | Устаревшие версии зависимостей без Dependency-Check | открыто |
| B-19 | Низкая | Бэк | `updateTicket` не проверяет принадлежность тикета (латентный IDOR) | открыто |
| B-20 | Низкая | Бэк | `importData` глотает исключения внутри `@Transactional` → частичный коммит | ✅ исправлено |
| B-21 | Инфо | Бэк | `/api/public/info` на самом деле требует JWT (расхождение контракта) | открыто |
| F-01 | Высокая* | Фронт | API/Keycloak по plaintext HTTP, токен уходит без TLS | открыто |
| F-02 | Средняя | Фронт | Нет logout и обработки истечения сессии | ✅ исправлено |
| F-03 | Средняя | Фронт | Интерцептор не обновляет токен, нет обработки 401 | ✅ исправлено |
| F-04 | Средняя | Фронт | Нет route guards; `accountId` из URL | ✅ исправлено |
| F-05 | Средняя | Фронт | IDOR через `debtId` в URL | ✅ исправлено |
| F-06 | Средняя/Низкая | Фронт | CSV: нет проверки MIME/размера/содержимого | открыто |
| F-07 | Низкая | Фронт | Сырые сообщения бэка в UI и технические детали в console | ✅ исправлено |
| F-08 | Низкая | Фронт | Имя иконки из API передаётся в `q-icon` (`img:`/`svguse:`) | ✅ исправлено |
| F-09 | Низкая | Фронт | Нет CSP | открыто |
| F-10 | Инфо | Фронт | `target="_blank"` без `rel="noopener noreferrer"` (неиспользуемый компонент) | открыто |
| F-11 | Средняя | Фронт | Устаревшие axios/quasar/form-data с известными advisory | ✅ исправлено |

## Выполненные исправления (2026-12-26, 2026-12-27)

Исправлены только пункты из запроса пользователя; остальные находки оставлены открытыми и задокументированы ниже.

- **B-01** — удалён `spring-boot-starter-data-rest` из `ma-arving/pom.xml`.
- **B-03** — добавлен `@Valid` на все endpoint-ы с `@RequestBody`, `@Valid` на вложенные `List<OperationDto>`, ограничения `@NotNull`/`@Size`/`@DecimalMin` в DTO аккаунта, категории, операции, тега и чека.
- **B-05, B-15, B-17** — `TicketService`: при создании чека `operation.setId(null)`, `ticketId` берётся из сохранённого тикета, проверяются владелец категории/тегов и неотрицательность сумм; `@NotNull` с `OperationDto.category` снят (операции без категории допустимы по бизнес-логике).
- **B-06** — `OperationTagService`: проверка `checkAccessToAccount` в `getTagById`, `getTagByName`, `saveTag`; запрещён merge чужого тега по `id` из тела.
- **B-07** — `CategoryService.saveCategory`: проверка доступа при создании, запрет смены `accountId`, проверка владельца `parent`; дерево категорий фильтруется по аккаунту (`CategoryRepository`).
- **B-08** — `HandlerException`: полное логирование через SLF4J со стеком вместо `printStackTrace()`, наружу только стабильные сообщения; `ImportController` логирует `IOException` и возвращает фиксированное сообщение.
- **B-13** — `SearchUtils.likeText` экранирует `\`, `%`, `_`; в `OperationRepository` добавлено `escape '\\'` для LIKE-запросов.
- **B-16** — `AccountRepository.addSum`: атомарный `@Modifying @Query` с проверкой `accountCreator`; `AccountService.addSum` делегирует в него.
- **B-20** — `ImportDataService.importData`: исключение логируется и пробрасывается как `ProcessException` наружу из `@Transactional` (полный rollback вместо частичного коммита); добавлены тесты успеха и отката (`ImportDataServiceTest`).
- **F-02** — `keycloak.js`: кнопка выхода в `WorkspaceLayout.vue` (`keycloak.logout()`), callbacks `onTokenExpired`/`onAuthLogout`/`onAuthRefreshError`, синхронизация выхода между вкладками через `BroadcastChannel`, очистка всех Pinia-сторов (`resetAllStores`) при выходе и 401 (`handleSessionExpired` в `axios.js`).
- **F-03** — `keycloak.js`: экспорт `getKeycloak`, `isAuthenticated`, `refreshToken` с одним in-flight promise; `axios.js` обновляет токен в request-интерцепторе и обрабатывает 401.
- **F-04** — `router/index.ts`: `beforeEach` для `/workspace/` проверяет аутентификацию и принадлежность `accountId` из URL списку доступных счетов.
- **F-05** — `debtStore.ts`: проверка принадлежности долга текущему счёту при загрузке по `debtId` и в мутациях; при чужом долге показывается уведомление и данные не отображаются.
- **F-07** — `ErrorHandler.ts` и `importStore.ts`: только whitelist-сообщения; `keycloak.js` не логирует полный объект ошибки OIDC.
- **F-08** — `DashboardPage.vue`: символ валюты из API больше не передаётся в `q-icon`; `safeCurrencySymbol()` в `formatters.ts` пропускает только whitelist обозначений и выводит их текстом.
- **F-11** — обновлены `axios` до 1.23.0, `quasar` до 2.27.0 (CVE-2026-73647 закрыт), `form-data` до 4.0.7, `esbuild` до 0.25.12 (GHSA-67mh-4wv8-2f99 закрыт), `@quasar/app-vite` до 1.11.0; в `resolutions` зафиксированы Node 18-совместимые `@quasar/vite-plugin@1.9.0` и `sass@1.97.0`. Осталась низкая advisory в `quasar <=2.32.1` (DOM Clobbering в `openURL` для SafariViewController), патч `>=2.32.2` требует Node >=22 — при переходе на Node 22 нужно обновить quasar.

Проверки после исправлений: `mvn -f ma-arving/pom.xml -DskipTests package` — успешно; `mvn -f ma-arving/pom.xml test` — 26 тестов, 0 ошибок; `npm run lint`, `npm run build` и smoke-запуск `npm run dev` (HTTP 200, 0 ошибок eslint/vue-tsc) в `ma-portal/porta-arving` — успешно; `yarn audit` по целевым пакетам: advisory `axios`, `form-data`, `esbuild` и CVE-2026-73647 (`quasar`) закрыты.

## Детали (бэкенд)

### B-01. spring-boot-starter-data-rest открывает репозитории наружу (Критическая)

`ma-arving/pom.xml:39-42` подключён `spring-boot-starter-data-rest`. `spring-data-rest-webmvc:4.2.3` подтверждён в `dependency:tree`. Все репозитории — публичные интерфейсы `JpaRepository` без `@RestResource(exported = false)` (например, `repository/AccountRepository.java:11-17`, `repository/TicketRepository.java:13-20`). Spring Data REST по умолчанию экспортирует их под корневым путём (`/accounts`, `/tickets`, `/operations`, `/categories`, `/debts`, ...).

Эксплуатация: любой аутентифицированный пользователь может выполнить `GET /accounts` и получить все счета всех пользователей (включая `current_state` и `user_portal_id`), а также `POST/PATCH/PUT/DELETE` к этим ресурсам — полностью минуя `AccountService.checkAccessToAccount`, `addSum` и остальные сервисные проверки.

Проверка в рантайме: `curl -H "Authorization: Bearer <token>" http://localhost:8091/accounts`.

Рекомендация: удалить `spring-boot-starter-data-rest` из `pom.xml` (предпочтительно), либо задать `spring.data.rest.detection-strategy=annotated` и явно закрыть все репозитории, либо ограничить `base-path` + `@RestResource(exported=false)`.

### B-02. Неограниченная генерация периодов отчёта (Высокая)

`service/ReportService.java:397-434`: `while (!cursor.isAfter(periodEnd))` добавляет по одному `ReportPeriod` на день/неделю/месяц/год без лимита. `web/dto/report/rq/ReportRequestDto.java:27-32` проверяет только `@NotNull` для дат и не ограничивает размер `categoryIds`/`tagIds`.

Эксплуатация: авторизованный пользователь передаёт `discreteness=DAY`, `periodBegin=1900-01-01`, `periodEnd=9999-12-31` → миллионы объектов periods и затем `rows × periods` ячеек (`ReportService.java:504-515`), что приводит к OOM и блокировке потока. На границе `9999-12-31` ещё и `bucketEnd.plusDays(1)` выбрасывает `DateTimeException`.

Рекомендация: ограничить максимальный диапазон (например, 366 дней для DAY, 10 лет для YEAR), ограничить общее число периодов и размер списков фильтров, добавить `@AssertTrue` на `periodBegin <= periodEnd`.

### B-03. Аннотации валидации не применяются (Высокая)

`@RequestBody` без `@Valid`:
- `web/controller/AccountController.java:34-37` (PUT),
- `web/controller/CategoryController.java:34`,
- `web/controller/DebtController.java:34,39,53`,
- `web/controller/TicketController.java:26,37`,
- `web/controller/upload/ImportController.java:40`.

При этом DTO содержат ограничения, которые никогда не срабатывают: `AccountDto.java:21-29`, `DebtDto.java:22-31`, `DebtOperationCreateRequestDto.java:17-22`, `TicketDto.java:23-32` (вложенный `List<OperationDto>` к тому же не помечен `@Valid`).

Кроме того, `CategoryDto` (`web/dto/category/CategoryDto.java:14-22`) и `UploadCsvResponseDto` (`web/dto/upload/UploadCsvResponseDto.java:14-19`) не содержат вообще никаких ограничений.

Рекомендация: добавить `@Valid` везде; добавить `@Valid` на вложенные коллекции; ввести `@DecimalMin("0.01")`/`@Digits` для сумм, `@Size` для строк и списков, `@NotNull` для обязательных полей `OperationDto`/`CategoryDto`/`UploadRecordDto`.

### B-04. Массовое присваивание и подмена баланса счёта (Высокая)

`service/AccountService.java:44-55` берёт `AccountDto` из тела, маппит его целиком (`web/mapper/AccountMapper.java:10-12`) и сохраняет. Поля `currentSum`, `created`, `actual` (`AccountDto.java:27,30,31`) попадают в сущность из запроса. Сохраняется только `accountCreator` (строка 52).

Эксплуатация: владелец счёта шлёт PUT с `currentSum=1000000000` и обходит правило «баланс меняется только через `addSum`»; так же можно восстановить удалённый счёт (`actual=true`) и подменить дату создания.

Рекомендация: отдельный request-DTO только с редактируемыми полями (`name`, `comment`, `currency`); `currentSum`, `created`, `actual`, `id`, `accountCreator` брать из загруженной сущности.

### B-05. IDOR при обновлении операции чека (Высокая)

`service/TicketService.java:105-135`: доступ проверяется по чеку старой операции (строки 107-110), но сохраняемая операция получает `ticketId` из тела запроса (строка 126), а также `category`, `purchaseId`, `tags` из тела без проверки принадлежности.

Эксплуатация: зная ID чужого чека, можно перенести свою операцию в него (запись в данные другого пользователя) и/или привязать категорию/теги другого аккаунта. Баланс при этом меняется на счёте, который прошёл проверку, то есть данные рассинхронизируются.

Рекомендация: всегда использовать `ticket.getId()` из найденной сущности, игнорировать `request.getTicketId()`; проверять, что category/tags/purchaseId относятся к тому же `accountId`.

### B-06. Теги: нет проверки доступа и merge чужой строки по `id` из тела (Высокая)

`service/OperationTagService.java:49-62`: `getTagById` и `getTagByName` не вызывают `accountService.checkAccessToAccount`. `saveTag` (24-38) маппит `id`, `name`, `color`, `sign`, `accountId` из тела и сохраняет через `repository.save` — при не-null `id` это `merge`, а не insert.

`service/TicketService.java:317-340` (`tagProcessing`) дополнительно копирует первый попавшийся клиентский `id` тега на всю группу тегов с тем же именем (325-328), а если в группе есть тег без `id`, вызывает `saveTag` с этим клиентским id (334-338). `getTagById` используется и при импорте (`service/upload/ImportDataService.java:226-243`).

Эксплуатация: перебором ID можно получить чужие названия/цвета тегов; комбинация «тег с чужим id + тег без id» перезаписывает чужую строку `operation_tag`, включая `account_id`.

Рекомендация: при создании принудительно `id=null`; искать существующий тег только по `(id, accountId)` текущего пользователя; не доверять `accountId` из DTO.

### B-07. `saveCategory`: нет проверки владельца при создании, `accountId`/`parent` из тела (Критическая)

`service/CategoryService.java:111-139`:
- при `id == null` (122-125) нет вызова `accountService.checkAccessToAccount` — `accountId` берётся прямо из тела;
- при обновлении проверяется старый `category.getAccountId()` (119), но затем `category.setAccountId(request.getAccountId())` (128);
- `parent` (129) не проверяется на принадлежность к тому же счёту.

`CategoryController.java:33-36` не ставит `@Valid`.

Эксплуатация: `POST /api/service/category` с `accountId=<жертва>` создаёт категорию в чужом счёте; обновление своей категории с чужим `accountId` «переезжает» её вместе с операциями и портит чужие отчёты. Запрос дерева (`findByParentAndFlagActivityTrueOrderByName`, строки 57, 75) не фильтрует children по аккаунту.

Рекомендация: вызывать `checkAccessToAccount(request.getAccountId())` в обеих ветках; при обновлении игнорировать `accountId` из тела; проверять `parent` по аккаунту; добавить отдельные create/update DTO и `@Valid`.

### B-08. Логирование и утечка сообщений об ошибках (Средняя)

- `exception/HandlerException.java:32-39`: `ProcessException` отдаёт клиенту `exception.getMessage()`. Сообщения содержат ID и пользовательские строки (`CategoryService.java:121,154,161`, `ImportDataService.java:250`, `AccountService.java:115`).
- `web/controller/upload/ImportController.java:28-35`: `IOException` перехватывается, **не логируется**, клиенту возвращается `"Ошибка: " + e.getMessage()` (пути/имена файлов).
- `exception/HandlerException.java:41-51`: в лог пишутся только класс и message, stack trace уходит в `printStackTrace()` в raw stderr, минуя настроенные appender-ы и MDC (`logback-local.xml:4,16`), без привязки к запросу/пользователю.
- `exception/HandlerException.java:22-30`: ошибки валидации не логируются вообще.

Рекомендация: единая точка логирования `log.error("...", ex)` с requestId и userId, стек в логах; наружу — стабильный код/сообщение без деталей; убрать `printStackTrace()` и возврат `getMessage()`.

### B-09. JWT: нет проверки аудитории и scoped-авторизации (Средняя)

`application.yaml:18-23` задаёт `issuer-uri` и `jwk-set-uri`, `SecurityConfiguration.java:22` включает resource server. Подпись и issuer проверяются, но `spring.security.oauth2.resourceserver.jwt.audiences` не задан; `azp`/scopes/роли нигде не проверяются. `SecurityHandler.java:16-21` приводит principal к `Jwt` без проверки типа и парсит `sub` как UUID.

Эксплуатация: токен, выданный тем же realm для другого клиента (например, `admin-cli` при `directAccessGrantsEnabled=true`, `realm-import.json:664`), будет принят API.

Рекомендация: настроить `audiences`, проверять `azp`, добавить требования к scope/role на уровне security filter chain, в `SecurityHandler` корректно обработать не-JWT principal.

### B-10. CORS/CSRF/сессионность (Средняя)

`@CrossOrigin` без аргументов на всех контроллерах (10 файлов) эквивалентен `origins="*"`. В `SecurityConfiguration.java` нет явных `cors(...)`, `csrf().disable()` и `sessionManagement(STATELESS)`; `authorizeHttpRequests` (`SecurityConfiguration.java:16-20`) открывает только `/`. Комментарий `http.cors(...disable())` (строка 15) не работает как конфигурация.

Рекомендация: явно перечислить доверенные origins (или убрать `@CrossOrigin` и настроить `CorsConfigurationSource`), для bearer-only API явно отключить CSRF и сессии, явно запретить не-JWT типы аутентификации.

### B-11. Секреты в репозитории (Средняя)

- `application.yaml:4-6`: дефолтные URL/логин/пароль БД, в том числе пароль `vgzzqszd`.
- `docker/docker-compose.yaml:16-17,34-39`: `postgres/postgres`, `password`, `admin/admin`.
- `docker/postgres/init/init.sh:11,74` и `docker/README.md:19`: те же пароли.

Для локального стенда это нормально, но при копировании конфигурации в prod — прямой компрометации. Рекомендация: убрать дефолты паролей, требовать env-переменные, хранить секреты вне Git.

### B-12. CSV-импорт: слабая валидация и скрытые ошибки (Средняя)

`service/upload/ImportDataService.java:57-66` и `142-151`: `line.split("[|]")` и доступ к `array[0..6]` без проверки длины → `ArrayIndexOutOfBoundsException` на любой кривой строке. Широкие `catch (Exception)` (124-126, 190-196) возвращают `false`/«Ошибка парсинга файла» без логирования. `ImportController.java:19-21` не проверяет Content-Type; в `application.yaml` нет лимитов `spring.servlet.multipart.*` (действуют дефолты 1/10 MB), нет лимита на число строк. `importDataModel` принимает модель без всякой валидации.

Рекомендация: проверять число колонок и тип файла, логировать ошибки с accountId и номером строки, ограничивать размер/число записей, валидировать модель при импорте.

### B-13. LIKE-шаблоны из пользовательского ввода (Низкая)

`util/SearchUtils.java:6-13` заменяет пробелы на `%` и оборачивает строку в `%...%`. Символы `%` и `_` из ввода остаются wildcard-ами: пользователь получает весь список операций вместо автодополнения. Это не SQL-инъекция (запросы параметризованы), но обход фильтра. Рекомендация: экранировать `%`, `_`, `\` и использовать `ESCAPE` в JPQL.

### B-14. Отсутствуют ограничения частоты запросов (Низкая)

Ни в конфигурации, ни в коде нет rate limiting / throttling. При тяжёлых запросах (см. B-02) один аккаунт может исчерпать пул БД. Рекомендация: поставить ограничения на уровне gateway/фильтра для endpoint-ов `/api/service/report*` и `/api/service/ticket/filter`, а также для попыток перебора ID (см. B-08).

### B-15. IDOR-запись через `OperationDto.id` при создании чека (Высокая)

`web/dto/ticket/TicketDto.java:31-33` не помечает `operations` как `@Valid`, а `web/mapper/OperationMapper.java:14-15` маппит `id` из тела в сущность. `OperationService.saveOperation` (`service/OperationService.java:29-40`) вызывает `repository.save(entity)` — при не-null `id` Hibernate выполняет `merge`, то есть UPDATE, а не INSERT.

Эксплуатация: отправить `POST /api/service/ticket` со своим `accountId`, но в `operations[].id` указать ID чужой операции — чужя record будет перезаписана и перепривязана к чеку атакующего, а баланс атакующего изменится. Проверки владельца самой операции нет.

Рекомендация: в `saveTicket` принудительно обнулять `id` у всех новых операций; если `id` передан — отклонять запрос; перед любым обновлением проверять владельца операции через её тикет/счёт.

### B-16. Гонка lost update при изменении баланса (Средняя)

`service/AccountService.java:86-99`: чтение `currentSum`, сложение и `save` идут в `@Transactional`, но без блокировки или `@Version`. Две параллельные транзакции читают одно значение, вторая перезаписывает первую. Аналогично `TicketService.changeCurrentSum` (179-192).

Эксплуатация: параллельные `POST /api/service/ticket` на один счёт → часть сумм теряется, баланс расходится с операциями.

Рекомендация: атомарный `@Modifying @Query("update Account a set a.currentSum = a.currentSum + :delta where a.id = :id")` с проверкой числа обновлённых строк, либо `SELECT ... FOR UPDATE` / `@Version` с retry.

### B-17. Отрицательные суммы операций (Средняя)

`OperationDto.sum` (`web/dto/operation/OperationDto.java:19-20`) имеет только `@NotNull`, причём `@Valid` на вложенных операциях отсутствует (B-03). `TicketService.changeCurrentSum` (184-191) для `EXPENDITURE` делает `sum.negate()`, поэтому отрицательная сумма расхода увеличивает баланс. Аналогично для долгов.

Рекомендация: `@DecimalMin("0.01")` + `@Digits` на всех суммах, серверная проверка в сервисе на случай обхода валидации.

### B-18. Устаревшие версии зависимостей (Средняя)

`pom.xml:10` — Spring Boot 3.2.3 (вне активной поддержки), `pom.xml:80` — Spring Framework 6.1.4, `pom.xml:105` — Hibernate 6.2.8.Final, `pom.xml:68` — PostgreSQL driver 42.6.1, `pom.xml:123` — Liquibase 4.24.0. Прямых уязвимых `log4j`/`commons-collections4` в pom нет, но transitive-деревья и известные CVE не проверялись автоматически.

Рекомендация: обновить до поддерживаемых веток и добавить OWASP Dependency-Check / `versions:display-dependency-updates` в CI.

### B-19. `updateTicket` не проверяет принадлежность тикета (Низкая, латентная)

`service/TicketService.java:74-101`: проверяется `request.getAccountId()`, но `ticketRepository.findById(request.getId())` может вернуть тикет другого счёта. Публичного `PUT /api/service/ticket` сейчас нет, но при появлении маршрута это станет IDOR.

Рекомендация: проверять `ticket.getAccountId()` и требовать совпадения с `request.getAccountId()`.

### B-20. `importData` глотает исключения внутри `@Transactional` (Низкая, латентная)

`service/upload/ImportDataService.java:47-128`: `catch (Exception e) { return Boolean.FALSE; }` внутри `@Transactional` не помечает транзакцию rollback-only — при падении посередине уже сохранённые чеки коммитятся. Метод пока не вызван через API, но при подключении станет проблемой целостности данных.

Рекомендация: не перехватывать исключение внутри транзакции или вызывать `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`.

### B-21. `/api/public/info` на самом деле требует JWT (Инфо)

`web/controller/HomeController.java:12-16` и `SecurityConfiguration.java:16-20`: `permitAll` задан только для `/`, а `/api/public/info` — под `anyRequest().authenticated()`. Это расхождение контракта, не уязвимость.

## Что проверено и проблем не найдено

- SQL-инъекции: нет `createNativeQuery`, `JdbcTemplate`, конкатенации в `@Query`; все JPQL используют именованные параметры (`repository/OperationRepository.java:17-39`); Criteria-запросы используют метамодель (`TicketService.java:228-246`).
- `SecurityHandler.getUserId()` берёт пользователя из JWT `sub`, а не из тела запроса; `TicketService.saveTicket` (54) и импорт (74, 94, 216) перезаписывают `user` из контекста безопасности.
- PUT/DELETE счетов, долги, отчёты, операции с чеками в основных сценариях вызывают `checkAccessToAccount`; `findOperations`/`findTickets` в отчётах фильтруются по `accountId`. Исключения — возможные IDOR в `updateOperationOfTicket`, тегах и категориях (B-05, B-06, B-07, B-15).

### Бэкенд: прочее

- HTTP-ответ для неперехваченных `RuntimeException` содержит только `"Непрeдвиденная ошибка"`; дефолты Spring Boot прячут stack trace; actuator и `server.error.*` не настроены. Проблемы только в частичном логировании и в `ProcessException` (B-08).
- Загрузка файлов не пишет на диск, не вызывает shell, не использует `ObjectInputStream`/XML-парсеры/`RestTemplate` с пользовательским URL — path traversal, XXE, deserialization и SSRF не найдены.
- Тела запросов не логируются; `show-sql` закомментирован; JWT/секретов в исходниках нет (кроме дефолтных паролей конфигурации, B-11).
- `Runtime.exec`, `ProcessBuilder`, `postMessage`, WebSocket, open redirect и логирование токенов не найдены.

## Раздел фронтенда

### F-01. plaintext HTTP для API и Keycloak (Высокая при не-локальном деплое)

`src/boot/axios.js:5` — `baseURL: 'http://localhost:8091'`; `src/boot/keycloak.js:7` — `url: 'http://localhost:8180/'`. При выкладке на любой хост, отличный от localhost, Bearer-токен и данные логина идут по незашифрованному каналу. MITM в сети перехватывает токен.

Рекомендация: URLs через env/рантайм-конфиг, только HTTPS, HSTS на reverse proxy. Локальный `localhost` оставить только для dev.

### F-02. Неполный жизненный цикл сессии (Средняя)

`src/boot/keycloak.js:12-15,21-25`: `login-required`, `checkLoginIframe: false`, нет `onTokenExpired`/`onAuthLogout`; logout в коде отсутствует. Пользователь, вышедший из Keycloak в другой вкладке, продолжает считаться авторизованным до `exp`; Pinia-сторы не очищаются.

Позитив: `keycloak-js@24.0.2` хранит токены в памяти, `localStorage` используется только для PKCE `code_verifier`; implicit/hybrid flow не включён.

Рекомендация: кнопка logout (`keycloak.logout()` + `clearToken()` + очистка сторов), callbacks на истечение/выход, при 401 — повторная аутентификация.

### F-03. Гонка обновления токена в интерцепторе (Средняя)

`src/boot/axios.js:11-17` отправляет `keycloak.token` без проверки срока жизни; обновление идёт отдельным таймером раз в 60 с (`keycloak.js:21-25`). Запрос между истечением токена и тиком таймера получает 401; ответного интерцептора нет, пользователь видит общее сообщение.

Рекомендация: `await keycloak.updateToken(30)` в request-интерцепторе с одним in-flight promise; response-интерцептор на 401 с очисткой состояния.

### F-04. Нет route guards; `accountId` из URL (Средняя)

`src/router/routes.ts:15-17` (`/workspace/:accountId`), `src/layouts/WorkspaceLayout.vue:63-76`, `src/stores/stuffStore.ts:48-51`. `beforeEach`/`meta.requiresAuth` нет. Подстановка чужого `accountId` в URL записывает его в `stuffStore`, после чего все сторы уходят к чужому счёту. Primary-защита — сервер (B-01, B-07), но клиентский guard нужен как defense-in-depth.

Позитив: внутри форм `accountId` берётся из `stuffStore`, а не из тела (`CategoryPage.vue:139-140`, `TicketEditPage.vue:103`, `DebtEditPage.vue:146-148`, `ReportPage.vue:1283-1290`, `ImportCsvPage.vue:299`).

Рекомендация: `router.beforeEach` проверяет `$keycloak.authenticated` и наличие `accountId` в списке счетов, полученном от сервера.

### F-05. IDOR через `debtId` в URL (Средняя)

`src/router/routes.ts:50-53`, `src/pages/debt/DebtEditPage.vue:109-120`, `src/stores/debtStore.ts:27,43-44,66-79`: `debtId` из URL используется для чтения/изменения/закрытия/удаления долга. На бэке (`DebtService`) доступ проверяется по счёту долга, то есть прямой утечки нет, но клиент не проверяет принадлежность долга выбранному счёту.

Рекомендация: передавать в стор `{accountId, debtId}` и проверять принадлежность; добавить guard на роут.

### F-06. CSV-загрузка: слабая клиентская валидация (Средняя/Низкая)

`src/pages/upload/ImportCsvPage.vue:9-16` — только `accept=".csv"`; `src/stores/importStore.ts:32-37` сразу кладёт `File` в `FormData`. Нет проверки размера, MIME и содержимого; бэк тоже не проверяет (B-12).

Рекомендация: ограничить размер на странице, проверять расширение/MIME, показывать ошибки по коду, а не raw `errorText`.

### F-07. Сырые ошибки в UI и логах (Низкая)

`src/common/ErrorHandler.ts:12-17` показывает `data.error`/`data.errors` как есть; `src/stores/importStore.ts:48-53` — сырой `errorText`; `src/boot/keycloak.js:31-32` логирует весь объект ошибки OIDC (могут быть URL с `code`/`state`).

Прямого XSS нет: Quasar `Notify` использует `innerHTML` только при `html: true`, а код его не передаёт.

Рекомендация: whitelist клиентских кодов/сообщений, в проде логировать краткий идентификатор вместо объекта ошибки.

### F-08. Динамическое имя иконки из API (Низкая)

`src/pages/DashboardPage.vue:24`: `<q-icon :name="item.currency.symbol"/>`. Quasar `QIcon` поддерживает префиксы `img:` и `svguse:`; скомпрометированное значение из справочника валют вызовет внешний запрос из браузера (утечка IP/Referer). Не XSS, но неожиданный канал.

Рекомендация: whitelist допустимых имён material-иконок.

### F-09. Отсутствует CSP (Низкая)

`index.html:1-20`, `quasar.config.js` — CSP нет. Рекомендуется заголовок:
`Content-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self' https://<api> https://<keycloak>; object-src 'none'; base-uri 'none'; frame-ancestors 'none'`.

### F-10. `target="_blank"` без `rel` (Инфо)

`src/components/EssentialLink.vue:5-6`. Компонент сейчас не используется; при динамической ссылке добавить `rel="noopener noreferrer"` и проверку origin.

### F-11. Устаревшие зависимости фронтенда (Средняя/Низкая)

Версии из `yarn.lock` (`package-lock.json` отсутствует, `npm audit` поэтому неприменим):

| Пакет | Версия | Advisory | Применимость |
| --- | --- | --- | --- |
| `axios` | 1.6.8 | CVE-2024-39338, CVE-2025-27152, CVE-2025-62718 — утечка `Authorization` при абсолютном URL / SSRF | Сейчас все URL статические; обновить минимум до 1.8.2, лучше 1.15+ |
| `form-data` | 4.0.0 | CVE-2025-7783 — предсказуемый boundary | В браузере используется нативный `FormData`; обновить до ≥4.0.4 |
| `quasar` | 2.15.1 | CVE-2026-73647 — prototype pollution в `extend()` (fixed 2.22.0) | Прямых вызовов с пользовательскими объектами нет; обновить |
| `esbuild` | 0.14.51/0.14.54 | GHSA-67mh-4wv8-2f99 — dev-сервер отдаёт исходники | Не светить dev-сервер в сеть; обновить тулчейн |
| `vite` | 2.9.18 | Устаревший major | Обновить вместе с `@quasar/app-vite` |
| `keycloak-js` | 24.0.2 | Подтверждённого advisory нет | Обновить при плановом апдейте; токены в памяти — хорошо |

### Фронтенд: что проверено и проблем не найдено

- XSS-синки: `v-html`, `innerHTML`, `outerHTML`, `insertAdjacentHTML`, `document.write`, `eval`, `new Function`, динамический `<component :is>` с пользовательским вводом — не найдены. Данные API попадают только в интерполяцию `{{ }}`.
- `Notify` не использует HTML-режим.
- Секреты, client secret и токены в исходниках отсутствуют; `account-key` — публичный clientId. `.env*` нет.
- Токены не попадают в URL; PKCE `S256` включён по умолчанию.
- `postMessage`, WebSocket, open redirect, `window.location = <user input>`, `console.log` с токенами, source maps в prod — не найдены.

## Приоритет исправления

1. **B-01** — убрать Spring Data REST (или закрыть все репозитории) и добавить тесты на 404 для `/accounts`, `/tickets`, `/operations`.
2. **B-07, B-04, B-05, B-06, B-15** — закрыть IDOR и mass assignment: проверка владельца на всех ветках, игнорировать `accountId`/`ticketId`/`id` из тела.
3. **B-02, B-03, B-17** — ограничить диапазон отчёта, включить `@Valid` и `@Valid` на вложенные коллекции, добавить ограничения сумм и строк.
4. **B-08** — единое логирование ошибок со стеком и correlation-id, убрать утечку `getMessage()` и `printStackTrace()`.
5. **B-09, B-10, F-01, F-03** — audience/JWT, явный CORS/stateless, HTTPS и корректное обновление токена.
6. **B-11, B-12, B-16, F-04, F-05, F-11** — секреты, CSV-валидация, блокировки баланса, route guards, обновление зависимостей.
7. **Остальное** — укрепление по остаточному приоритету.

*Примечание: это статический аудит без exploit-проверки в рантайме. Для B-01 достаточно поднять приложение и выполнить `curl -H "Authorization: Bearer <token>" http://localhost:8091/accounts`; для B-02 — отправить отчёт с диапазоном `1900-01-01 … 9999-12-31` под контролем мониторинга памяти.*

F-01 помечен «Высокая*»: риск реализуется при деплое на не-localhost хост; для текущего локального стенда это просто хардкод адресов.
