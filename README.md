# Сервис мониторинга доступности приложений

Выполнил: Суге-Маадыр Темир Чаяанович, группа 9-ПРГ401

Учебная и производственная практика по профессиональному модулю ПМ.11 «Разработка, администрирование и защита баз данных».

Сервис автоматически проверяет доступность программных систем по их HTTP-адресам, сохраняет результаты каждой проверки в базу данных PostgreSQL и отдаёт статистику в формате JSON: периоды недоступности за заданный интервал времени и процент доступности.

Состояние проверяемого приложения определяется по формату Spring Boot Actuator Health: приложение отдаёт `{"status":"UP"}` или `{"status":"DOWN", ...}`. Сервис сам также открывает `/actuator/health`, поэтому его можно контролировать другим таким же сервисом или указать его адрес в качестве примера при тестировании.

## Соответствие заданию

| Требование задания | Реализация |
| --- | --- |
| Авторизация, пользователи в БД | Таблица `users`, пароли хранятся в виде BCrypt-хэша, после входа выдаётся JWT-токен. Роли `ADMIN` и `USER` |
| API конфигурирования для администраторов | Только администратор может создавать, изменять и удалять контролируемые приложения: `POST/PUT/DELETE /api/services` |
| Приложение отдаёт состояние `{"status":"UP\|DOWN"}` | Проверка выполняется GET-запросом к URL приложения, поле `status` в JSON разбирается по формату Actuator Health (ссылки на документацию — ниже) |
| API данных в JSON: периоды недоступности за время | `GET /api/services/{id}/downtime?from=&to=` |
| API данных в JSON: процент доступности за время | `GET /api/services/{id}/availability?from=&to=` |
| Сбор метрик периодически по cron | `@Scheduled(cron = ...)` с настраиваемым выражением, по умолчанию каждые 30 секунд |
| Различные проблемы недоступности в общей статистике | Каждая проверка сохраняет тип ошибки (`error_type`), HTTP-код, время отклика и текст ошибки; счётчики ошибок возвращаются в `errorCounts` доступности сервиса и общей статистики |
| Java, СУБД PostgreSQL | Java 21, Spring Boot 3.5, PostgreSQL 17. Для быстрого запуска без PostgreSQL есть профиль `h2` |

## Требования

- JDK 21 или новее. Maven устанавливать необязательно: в репозитории лежат скрипты Maven Wrapper (`mvnw`, `mvnw.cmd`), они скачивают Maven 3.9.11 сами.
- Для основного запуска: PostgreSQL 17 и право создать базу данных. База `service_monitoring` может быть пустой: таблицы создаст миграция Flyway `V1__init.sql` при первом запуске.
- Либо Docker с Docker Compose: тогда устанавливать ничего не нужно, поднимутся и PostgreSQL, и приложение.

## Запуск через Docker Compose (самый простой способ)

```bash
git clone https://github.com/fjgbnjkdfgb/service-monitoring.git
cd service-monitoring
docker compose up --build
```

После запуска:

- приложение: `http://localhost:8080`
- проверка самого сервиса: `http://localhost:8080/actuator/health` вернёт `{"status":"UP"}`
- PostgreSQL: `localhost:5432`, база `service_monitoring`

Остановка: `docker compose down`. Данные PostgreSQL сохраняются в именованном томе `pgdata` и не пропадают при остановке контейнеров, сброс делается командой `docker compose down -v`.

## Запуск локально с PostgreSQL

Шаг 1. Создать пустую базу данных:

```bash
psql -U postgres -c "CREATE DATABASE service_monitoring;"
```

Пароль пользователя `postgres` должен совпадать с `DB_PASSWORD` (по умолчанию `postgres`). Если доступы другие, задайте свои переменные окружения (см. таблицу ниже).

Шаг 2. Запустить приложение:

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

Шаг 3. Проверить, что сервис поднялся:

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

## Запуск без PostgreSQL (профиль h2, для проверки интерфейса API)

Если PostgreSQL нет, приложение можно запустить с встраиваемой базой H2. Данные в этом режиме хранятся в файле `./data/service-monitoring.mv.db` и сохраняются между перезапусками:

```bash
mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Основной режим при этом не меняется: API, авторизация и статистика те же. В рабочей среде используется PostgreSQL.

## Учётные записи

При первом запуске, если таблица пользователей пустая, автоматически создаётся администратор:

| Логин | Пароль | Роль |
| --- | --- | --- |
| `admin` | `admin123` | `ADMIN` |

> Пароли храните в переменных окружения `ADMIN_USERNAME` / `ADMIN_PASSWORD`, в рабочей среде пароль администратора по умолчанию обязательно сменить. Пользователи, зарегистрированные через `POST /api/auth/register`, получают роль `USER`: они могут читать список сервисов и статистику, но не могут добавлять и изменять сервисы.

## Переменные окружения

| Переменная | По умолчанию | Описание |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | Порт HTTP-сервера |
| `DB_URL` | `jdbc:postgresql://localhost:5432/service_monitoring` | URL подключения к PostgreSQL |
| `DB_USERNAME` | `postgres` | Пользователь PostgreSQL |
| `DB_PASSWORD` | `postgres` | Пароль пользователя PostgreSQL |
| `JWT_SECRET` | `dev-secret-key-change-me-in-production-32` | Секрет подписи JWT, минимум 32 символа. В рабочей среде задать обязательно |
| `JWT_EXPIRATION_HOURS` | `24` | Время жизни токена в часах |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | `admin`, `admin123` | Данные первичного администратора |
| `MONITORING_CRON` | `0/30 * * * * *` | Cron-выражение периодических проверок (формат Spring: секунда, минута, час, день, месяц, день недели) |
| `MONITORING_TIMEOUT_MS` | `3000` | Тайм-аут подключения и ответа проверяемого сервиса, мс |

Пример для запуска на другом порте с другим cron (каждую минуту):

```bash
MONITORING_CRON="0 * * * * *" SERVER_PORT=8081 ./mvnw spring-boot:run
```

## API

Во всех запросах, кроме регистрации, входа и `/actuator/health`, нужен заголовок:

```
Authorization: Bearer <токен>
```

Токен получается после входа. Если токена нет или он истёк, API отвечает `401 {"error":"Требуется авторизация"}`, если прав недостаточно — `403`.

### Авторизация

Регистрация (создаётся пользователь с ролью `USER`, сразу возвращается токен):

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"operator","password":"secret123"}'
```

Ответ `201 Created`:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "operator",
  "role": "USER",
  "expiresAt": "2026-12-14T18:40:00.123456"
}
```

Вход:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}'
```

Неверный пароль — `401 {"error":"Неверный логин или пароль"}`, повторная регистрация того же логина — `409`.

### Сервисы: список для мониторинга

Только администратор (`ADMIN`):

```bash
# добавить сервис
curl -X POST http://localhost:8080/api/services \
  -H 'Authorization: Bearer <токен>' \
  -H 'Content-Type: application/json' \
  -d '{"name":"lk-app","url":"http://localhost:8081/actuator/health","description":"Личный кабинет"}'

# изменить (полное обновление полей; enabled можно опустить)
curl -X PUT http://localhost:8080/api/services/1 \
  -H 'Authorization: Bearer <токен>' \
  -H 'Content-Type: application/json' \
  -d '{"name":"lk-app","url":"http://localhost:8081/actuator/health","enabled":false}'

# удалить вместе с журналом проверок
curl -X DELETE http://localhost:8080/api/services/1 \
  -H 'Authorization: Bearer <токен>'
```

URL должен начинаться с `http://` или `https://`, иначе API ответит `400`. Дублирующееся имя — `409`. Отключённый сервис (`enabled=false`) не проверяется по расписанию, но доступен для ручной проверки и статистики.

Чтение доступно любому авторизованному пользователю:

```bash
curl http://localhost:8080/api/services -H 'Authorization: Bearer <токен>'
curl http://localhost:8080/api/services/1 -H 'Authorization: Bearer <токен>'
```

В ответе есть `lastStatus` и `lastCheckedAt` — результат последней проверки.

### Проверки

```bash
# внеочередная проверка одного сервиса (только ADMIN), ответ — созданная запись журнала
curl -X POST http://localhost:8080/api/services/1/check-now -H 'Authorization: Bearer <токен>'

# журнал проверок с пагинацией: новые сверху, по умолчанию последние 50
curl "http://localhost:8080/api/services/1/checks?from=2026-12-13T00:00:00&to=2026-12-14T00:00:00&page=0&size=50" \
  -H 'Authorization: Bearer <токен>'
```

Параметры периода `from` и `to` необязательны. Если они не заданы, берётся интервал «последние 24 часа». Формат дат — ISO: `2026-12-13T18:30:00`.

### Доступность за период

```bash
curl "http://localhost:8080/api/services/1/availability?from=2026-12-13T00:00:00&to=2026-12-14T00:00:00" \
  -H 'Authorization: Bearer <токен>'
```

Ответ:

```json
{
  "serviceId": 1,
  "serviceName": "demo-app",
  "from": "2026-12-13T00:00:00",
  "to": "2026-12-14T00:00:00",
  "totalChecks": 9,
  "upChecks": 3,
  "downChecks": 6,
  "availabilityPercent": 33.33,
  "downtimePeriods": [
    {
      "start": "2026-12-13T18:38:38.349051",
      "end": "2026-12-13T18:38:45.948686",
      "durationSeconds": 7,
      "ongoing": false,
      "checks": 6,
      "errorTypes": ["STATUS_DOWN", "HTTP_ERROR", "CONNECTION_REFUSED", "INVALID_RESPONSE", "TIMEOUT"]
    }
  ],
  "errorCounts": {
    "STATUS_DOWN": 1,
    "HTTP_ERROR": 1,
    "CONNECTION_REFUSED": 1,
    "INVALID_RESPONSE": 1,
    "TIMEOUT": 2
  }
}
```

Отдельный список периодов (без процента и счётчиков) отдаёт `GET /api/services/{id}/downtime?from=&to=`.

Правила расчёта:

- `availabilityPercent = upChecks / totalChecks * 100`, округление до двух знаков. Если за период проверок не было, процент равен `0.0` при `totalChecks = 0`.
- Период недоступности объединяет несколько подряд идущих проверок со статусом `DOWN`. Его начало — первая проверка `DOWN`, конец — следующая проверка `UP`. Если сервис так и не восстановился к концу выборки, конец периода равен времени последней проверки `DOWN`, а поле `ongoing` равно `true`.
- `errorTypes` периода — различные типы ошибок внутри периода в порядке первого появления, `errorCounts` — сколько раз каждый тип встретился за весь период.

### Общая статистика

```bash
curl "http://localhost:8080/api/statistics?from=2026-12-13T00:00:00&to=2026-12-14T00:00:00" \
  -H 'Authorization: Bearer <токен>'
```

Ответ содержит период, массив сервисов с их процентом доступности и полем `errorCounts` по каждому сервису, а также суммарные счётчики ошибок по всем сервисам (`errorCounts` верхнего уровня). Сюда попадают и недоступные сервисы, и те, что отключены: отсутствие проверок отражается нулевыми счётчиками.

## Как определяется доступность

При каждой проверке выполняется GET-запрос на URL сервиса с заголовком `Accept: application/json` и тайм-аутом `MONITORING_TIMEOUT_MS` на подключение и на весь ответ.

| Ситуация | Статус проверки | `error_type` |
| --- | --- | --- |
| HTTP 2xx и JSON с `"status": "UP"` | `UP` | — |
| HTTP 2xx и `"status"` не `UP` (`DOWN`, `OUT_OF_SERVICE`, `UNKNOWN` и т. п.) | `DOWN` | `STATUS_DOWN` |
| HTTP не 2xx (например, 503) | `DOWN` | `HTTP_ERROR`, код сохраняется в `http_status` |
| Ответ дольше тайм-аута | `DOWN` | `TIMEOUT` |
| Соединение отклонено / канал закрыт | `DOWN` | `CONNECTION_REFUSED` |
| Имя узла не разрешилось | `DOWN` | `UNKNOWN_HOST` |
| Ошибка SSL при установке соединения | `DOWN` | `SSL_ERROR` |
| Ответ не JSON, пустой или без поля `status` | `DOWN` | `INVALID_RESPONSE` |
| Прочие сетевые ошибки | `DOWN` | `UNKNOWN_ERROR` |

Для каждой проверки в таблице `availability_checks` сохраняются время, статус, HTTP-код (если был ответ), время отклика в миллисекундах, тип и текст ошибки. Поэтому общая статистика показывает не только «сколько сервис лежал», но и по каким причинам.

Формат `status` соответствует документации Spring Boot Actuator Health: https://docs.spring.io/spring-boot/api/rest/actuator/health.html — корневое поле `status` плюс необязательные `components` и `details` у компонентов. Мониторинг ориентируется на корневое поле, как это делают внешние системы надзора.

## База данных

Миграция Flyway `src/main/resources/db/migration/V1__init.sql` создаёт три таблицы (тот же DDL лежит в `sql/schema.sql` для ручного применения и изучения):

- `users` — пользователи: логин (уникальный), BCrypt-хэш пароля, роль (`ADMIN`/`USER`, ограничено CHECK), признак `enabled`, дата создания.
- `monitored_services` — контролируемые приложения: имя (уникальное), URL health-эндпоинта (CHECK: начинается с `http://` или `https://`), описание, признак включённости, дата создания.
- `availability_checks` — журнал проверок: ссылка на сервис с `ON DELETE CASCADE`, время проверки, статус `UP`/`DOWN` (CHECK), HTTP-код, время отклика, тип и текст ошибки.

Индексы: составной `idx_checks_service_time (service_id, checked_at)` под выборки доступности и журнала, `idx_checks_checked_at` под общие запросы за период, `idx_checks_error_type` под подсчёт причин недоступности.

Проверка соответствия JPA-моделей и схемы выполняется при старте (`ddl-auto=validate`): если таблицы не соответствуют сущностям, приложение не запустится, а не создаст лишние колонки молча.

## Структура проекта

```
src/main/java/ru/nsuem/monitoring/
  MonitoringApplication.java        точка входа, планировщик включён здесь
  config/
    SecurityConfig.java             правила доступа, кодировщик паролей, ответы 401/403
    AdminInitializer.java           создание первичного администратора
  security/
    JwtService.java                 выдача и проверка JWT
    JwtAuthFilter.java              фильтр токенов
    AppUserDetailsService.java      загрузка пользователей из БД для Spring Security
    JwtProperties.java              секрет и срок жизни токена
  user/                             пользователи и авторизация
    User.java, Role.java, UserRepository, UserService, AuthController, DTO
  service/                          конфигурирование контролируемых сервисов
    MonitoredService.java, MonitoredServiceRepository,
    MonitoredServiceService, MonitoredServiceController, DTO
  check/                            проверки и статистика
    AvailabilityCheck.java          запись журнала проверки
    HealthChecker.java              HTTP-запрос и разбор ответа Actuator
    HealthResult.java, CheckStatus.java, ErrorType.java
    AvailabilityCalculator.java     периоды, процент, счётчики ошибок
    MonitoringService.java          выполнение проверок и построение отчётов
    ScheduledHealthCheck.java       cron-запуск проверок
    MonitoredServiceController.java проверки, доступность и периоды одного сервиса
    StatisticsController.java       общая статистика GET /api/statistics
  common/
    GlobalExceptionHandler.java     единый формат ошибок API
    PeriodRange.java                период from/to и его значение по умолчанию
    исключения: не найдено (404), конфликт (409), не авторизован (401)
src/main/resources/
  application.properties            PostgreSQL, Flyway, cron, JWT, actuator
  application-h2.properties         профиль h2 без PostgreSQL
  db/migration/V1__init.sql         схема базы данных
sql/schema.sql                      тот же DDL отдельным файлом
Dockerfile, docker-compose.yml      контейнерный запуск с PostgreSQL
```

## Тесты

```bash
mvnw.cmd test
```

22 теста: разбор ответов Actuator и классификация ошибок сети (`HealthCheckerTest`), слияние периодов недоступности, процент и группировка ошибок (`AvailabilityCalculatorTest`), сквозные сценарии API на встроенной H2: регистрация, вход, дубли, роли, создание сервиса, пустая доступность, неверный период, доступ без токена (`MonitoringApiIntegrationTest`).

## Развёртывание и сопровождение

1. Подготовить окружение: сервер с Docker, открыть порт `8080`, задать в `.env` рядом с `docker-compose.yml` (или в окружении) значения `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_PASSWORD` и при необходимости `MONITORING_CRON`.
2. Установить приложение: `docker compose up -d --build`. PostgreSQL поднимается первым и проходит проверку готовности, приложение создаёт таблицы миграцией Flyway и первичного администратора, если его ещё нет.
3. Проверить работу в рабочей среде: `GET /actuator/health` должен вернуть `{"status":"UP"}`; добавить свой сервис через API, выполнить `check-now` и запрос доступности за текущий день. Для наблюдаемости снаружи сервис сам отдаёт health в том же формате, который читает у других.
4. Сопровождение: журнал проверок пишется автоматически по cron; история хранится в PostgreSQL в томе `pgdata`. Для обновления достаточно пересобрать образ и перезапустить контейнер: схема при необходимости будет до-мигрирована Flyway, данные пользователей и проверок сохранятся.

## Производственная практика

Производственная практика развивает тот же проект до промышленного уровня. Добавлены:

- миграция Flyway `V2__production_practice.sql`: поля `last_status`, `last_checked_at` в `monitored_services`, поля `check_source`, `error_reason` в `availability_checks`, таблицы `audit_log` и `backup_log`;
- представления `v_service_status`, `v_availability_24h`, `v_downtime_periods`, `v_checks_security_invoker`;
- хранимая функция `calc_availability_percent(service_id, from, to)`, процедура `refresh_service_status(service_id)`;
- триггеры `trg_services_audit`, `trg_users_audit` (аудит без сохранения хэша пароля), `trg_checks_service_status` (денормализация статуса), `trg_users_protect_last_admin` (запрет удаления последнего администратора);
- методы API `/api/db-reports/availability`, `/api/db-reports/service-status`, `/api/db-reports/downtime-periods`, `/api/db-reports/checks-invoker`;
- роли СУБД `monitoring_admin`, `monitoring_app`, `monitoring_viewer` и скрипт `sql/roles.sql`;
- скрипты резервного копирования `scripts/backup.ps1` и `scripts/backup.sh` с журналом `backup_log`;
- интерфейс администратора MS Access: `access/ServiceMonitoring.accdb` (формы `frmMain`, `frmServices`, `frmStatus`, `frmChecks`, `frmBackupLog`; отчёты `rptServiceStatus`, `rptDowntime`, `rptAvailability24h`);
- документация: `docs/schema.dbml`, схемы и скриншоты в `docs/figures` и `docs/access`, текстовые логи проверок в `docs/logs`.

### Роли СУБД и запуск под минимальными правами

После применения миграций выполните от имени администратора PostgreSQL:

```bash
psql -U postgres -d service_monitoring -f sql/roles.sql
```

Скрипт создаёт роли `monitoring_admin` (пароль `Admin_12345`), `monitoring_app` (`App_12345`), `monitoring_viewer` (`Viewer_12345`) и выдаёт права по матрице. Пароли приведены для учебного запуска, в рабочей среде их нужно заменить.

Запуск приложения под ролью `monitoring_app` (миграции уже применены администратором, поэтому Flyway отключён):

```bash
DB_USERNAME=monitoring_app DB_PASSWORD=App_12345 FLYWAY_ENABLED=false ./mvnw spring-boot:run
```

### MS Access через ODBC

1. Установите 64-битный драйвер psqlODBC 17 (файл `psqlodbc_x64.msi`).
2. Создайте 64-битный пользовательский DSN `ServiceMonitoringPG`: драйвер `PostgreSQL Unicode(x64)`, сервер `localhost`, порт `5432` (в тестовом кластере использовался `5433`), база `service_monitoring`, пользователь `monitoring_app`, пароль `App_12345`, SSL mode `require`.
3. Откройте `access/ServiceMonitoring.accdb`. Формы и отчёты работают со связанными таблицами и представлениями PostgreSQL по DSN; при переносе на другой компьютер обновите DSN или переподключите связанные таблицы.

### Резервное копирование и восстановление

PowerShell (Windows):

```powershell
.\scripts\backup.ps1 -Port 5432 -Database service_monitoring -UserName postgres -Password <пароль> -BackupDir .\backups
```

Linux:

```bash
PGHOST=localhost PGPORT=5432 PGDATABASE=service_monitoring PGUSER=postgres PGPASSWORD=<пароль> ./scripts/backup.sh
```

Скрипт создаёт дамп `pg_dump -Fc`, записывает строку в `backup_log` (статус, размер, длительность) и возвращает ненулевой код при ошибке. Пример регистрации задания в Windows Task Scheduler:

```powershell
schtasks /Create /TN "ServiceMonitoring_Backup" /TR "powershell -ExecutionPolicy Bypass -File C:\service-monitoring\scripts\backup.ps1 -Port 5432 -Database service_monitoring -UserName postgres -Password <пароль> -BackupDir C:\backups" /SC DAILY /ST 20:00 /F
```

Строка cron для Linux:

```cron
0 20 * * * PGHOST=localhost PGPORT=5432 PGDATABASE=service_monitoring PGUSER=postgres PGPASSWORD=<пароль> /opt/service-monitoring/scripts/backup.sh >> /var/log/service-monitoring-backup.log 2>&1
```

Проверка восстановления в отдельную базу:

```bash
createdb -U postgres service_monitoring_restore
pg_restore -U postgres -d service_monitoring_restore --exit-on-error backups/service_monitoring_YYYYMMDD_HHMMSS.dump
psql -U postgres -d service_monitoring_restore -c "SELECT * FROM v_service_status;"
```

### SSL/TLS и pg_hba.conf

В `postgresql.conf`: `listen_addresses = 'localhost'`, `ssl = on`, `ssl_cert_file = 'server.crt'`, `ssl_key_file = 'server.key'`. В `pg_hba.conf` для localhost используются только строки `hostssl ... scram-sha-256`, поэтому подключения без SSL отклоняются. Проверка: `psql "host=localhost port=5432 user=postgres dbname=service_monitoring sslmode=require" -c "SELECT ssl, version FROM pg_stat_ssl WHERE pid=pg_backend_pid();"`.

## Возможные проблемы

- `Connection refused` при запуске без Docker — PostgreSQL не запущен или `DB_URL`/`DB_PASSWORD` не совпадают с реальными. Проверьте `psql`, затем адрес и пароль.
- Приложение падает с ошибкой про длину секрета JWT — секрет короче 32 символов. Задайте `JWT_SECRET` длиннее.
- `Port 8080 was already in use` — задайте другой `SERVER_PORT` или остановите процесс на этом порту.
- В Windows PowerShell `curl` является псевдонимом `Invoke-WebRequest`, поэтому примеры выше выполняйте в Git Bash либо вызывайте `curl.exe`.
