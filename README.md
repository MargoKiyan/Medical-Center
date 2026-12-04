# Medical Center

Навчальна інформаційна система приватного багатопрофільного медичного центру
для курсової роботи з проєктування й адміністрування баз даних.
Основна СУБД — PostgreSQL. Застосунок призначений для локальної навчальної демонстрації.

## Поточний стан

Фінальний статус для локальної навчальної демонстрації — **READY**.

Етап 1 завершено: PostgreSQL 17.12, Flyway V1–V5, SQL-перевірки та окрема demo-БД перевірені.
Налаштовано production-профіль Vaadin, executable JAR і двоконтейнерний Compose; фактичні результати — у [фінальній перевірці](docs/development/final-verification.md).
Реалізовано десять Hibernate-сутностей; повторний аудит завершено зі статусом
**READY WITH MINOR ISSUES**. Реалізовано десять репозиторіїв; їхня фінальна
перевірка також має статус **READY WITH MINOR ISSUES**. Додано HTTP-автентифікацію, рольові кабінети й модулі пацієнтів, користувачів, лікарів, спеціальностей, медичних послуг, робочих графіків, прийомів і медичних записів через сервіси, REST та Vaadin. Також реалізовано адміністративну статистику та Q01–Q10. Деталі: [аудит Hibernate](docs/development/hibernate-final-audit.md)
та [перевірка репозиторіїв](docs/development/repository-verification.md).
Повні вимоги: [project-requirements.md](docs/development/project-requirements.md).
Фактичні перевірки: [implementation-report.md](docs/development/implementation-report.md).
Перевірка БД: [database-verification.md](docs/database/database-verification.md).
Реєстр джерел: [references.md](docs/references.md).
Історичне завдання щодо БД: [№ 02](docs/development/task-02-requirements.md).


## Розгортання для локальної демонстрації

1. Встановіть Docker Desktop/Engine з Compose. Створіть локальний `.env` із `.env.example` і задайте власний `DB_PASSWORD`; не додавайте файл до Git.
2. Для двох контейнерів виконайте `docker compose --profile container up -d --build --wait`. Застосунок буде на `http://localhost:8080`, PostgreSQL прив’язано тільки до `127.0.0.1:5432`. Для іншого порту задайте `APP_PORT` або `DB_PORT` у локальному середовищі.
3. При першому старті Flyway застосовує V1–V5. База не містить користувачів; окреме одноразове наповнення синтетичними даними та створення першого адміністратора описані в [інструкції розгортання](docs/development/deployment-guide.md). Не запускайте demo SQL повторно.
4. Для IDE запускайте `docker compose up -d --wait db` і застосунок з JDK 27 та змінними `DB_URL`, `DB_USER`, `DB_PASSWORD`; Compose `.env` сам по собі не передає їх локальному Java-процесу.

ER-діаграма: [SVG](docs/database/medical_center_erd.svg), [PDF](docs/database/medical_center_erd.pdf).

| Роль | Основні можливості |
|---|---|
| ADMIN | Адміністрування, довідники, графіки, запис, адміністративна історія та статистика. |
| RECEPTIONIST | Пацієнти, перегляд довідників і графіків, запис та адміністративна історія. |
| DOCTOR | Власні графіки та прийоми, завершення консультації та власні медичні записи. |

REST-ресурси: `/api/users`, `/api/patients`, `/api/doctors`, `/api/specialties`, `/api/services`, `/api/schedules`, `/api/appointments`, `/api/medical-records`, `/api/statistics`. Запити запису потребують сесії та CSRF. Для перевірки з JDK 27 використовуйте `./mvnw -Dspring.test.context.cache.maxSize=8 clean verify` із DB_URL окремої тестової PostgreSQL-бази. Production JAR: `./mvnw -Pproduction -DskipTests package`, далі `java -jar target/medical-center-0.0.1-SNAPSHOT.jar` із налаштованими DB_URL/DB_USER/DB_PASSWORD.

Система навчальна: для реального впровадження потрібні HTTPS, керування секретами та привілеями, резервування й аудит доступу. Облік оплат відсутній.

## Стек і архітектура

Java 27, Spring Boot 4.2.0, Maven 3.9.11 через Wrapper, Vaadin Flow 25.3.7,
Spring Data JPA, Hibernate ORM, Jakarta Persistence/Validation, Spring Security,
Flyway з PostgreSQL-модулем, PostgreSQL JDBC, PostgreSQL 17, Docker Compose, Git.
JUnit надається Spring Boot Test. Hibernate/Security/Flyway управляються Boot BOM;
Vaadin — окремим BOM. H2 має test scope, не потрапляє до робочого JAR.

Модульний моноліт: Vaadin та REST → спільні services → repositories →
Hibernate/Jakarta Persistence → PostgreSQL. Серверні Vaadin-компоненти не
викликають власний REST через HTTP. Security увімкнено; базову інтеграцію Vaadin і HTTP-автентифікації перевірено.
Межі та особливості CSRF описано в [security-design.md](docs/development/security-design.md).

## Передумови та запуск PostgreSQL

Потрібні JDK 27, Docker Engine із Compose та доступ до Maven Central.
До запуску переконайтеся, що порт 5432 вільний і немає іншої придатної
ізольованої навчальної БД. Наявну сумісну БД використовуйте через DB_URL,
не запускаючи другий контейнер.

```sh
java -version
javac -version
./mvnw -version
docker ps
test -e .env || cp .env.example .env
```

Заповніть DB_PASSWORD у локальному `.env`, не додавайте цей файл до Git.
Compose читає `.env` автоматично; Spring Boot його автоматично не читає.
Для запуску Spring Boot експортуйте DB_URL, DB_USER і DB_PASSWORD через
налаштування середовища IDE або оболонки. Не вводьте пароль у командний рядок.

```sh
docker compose up -d --wait db
docker compose ps
```

Compose використовує `postgres:17-alpine`, іменований volume, healthcheck,
UTC та прив’язку `127.0.0.1:5432`. Не видаляйте volumes для «виправлення» помилок.
POSTGRES_USER в цьому навчальному Compose має розширені привілеї.
У реальному середовищі розділяйте ролі мігратора й застосунку.
Перевірте доступність btree_gist перед міграціями:

```sh
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "SELECT name, installed_version FROM pg_available_extensions WHERE name = '\''btree_gist'\'';"'
```

## Flyway та запуск застосунку

Оригінальні міграції з medical_center_sql_flyway.zip уже скопійовано без змін до
`src/main/resources/db/migration/`:

1. `V1__create_tables.sql`
2. `V2__add_constraints.sql`
3. `V3__create_indexes.sql`
4. `V4__create_views.sql`
5. `V5__insert_reference_data.sql`

У свіжому клоні: `shasum -a 256 -c docs/database/published-sql-checksums.sha256`. Незмінний історичний [sql-checksums.sha256](docs/database/sql-checksums.sha256) додатково перевіряється лише за наявності локального оригіналу `scripts/sql/demo_data.sql`, який не публікується через відкриті навчальні облікові дані.
Консолідований [medical_center_full.sql](docs/database/medical_center_full.sql) —
альтернативний лістинг для курсової; **не запускати разом із Flyway**.
fail-on-missing-locations=true залишено для виявлення відсутніх ресурсів.
Не застосовуйте Flyway clean/repair/baseline для обходу помилок.

```sh
./mvnw verify
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

Повторіть запуск після успішного першого старту: V1–V5 мають залишитися
в історії без повторного виконання. Flyway є єдиним механізмом створення схеми;
Hibernate використовує validate для наявних сутностей; перевірки обмежень SQL
та інтеграційні тести виконуються окремо.

## Профілі

- `postgres` — стандартний; DB_URL/DB_USER/DB_PASSWORD, Flyway, ddl-auto=validate,
  open-in-view=false, SQL init вимкнено. Зберігання моментів часу — UTC,
  бізнес-час — Europe/Kyiv.
- `h2` — тільки явно активовані допоміжні тести з test classpath;
  in-memory, Flyway вимкнено, create-drop. Не запускати разом із postgres.
  EXCLUDE/GiST/btree_gist перевіряються тільки на PostgreSQL.

## Локальний запуск демонстрації

Для наявної окремої `medical_center_demo` (демонстраційні дані вже завантажені) з кореня проєкту, у новій оболонці з JDK 27:

```sh
cd /Users/margokyian/IdeaProjects/medical-center
docker compose up -d --wait db
set -a
source .env
set +a
export DB_URL='jdbc:postgresql://localhost:5432/medical_center_demo?options=-c%20default_transaction_read_only%3Don'
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

`.env` має містити значення, сумісні з синтаксисом оболонки; якщо ні, передайте DB_USER і DB_PASSWORD через середовище IDE. Відкрийте `http://localhost:8080/login`. Синтетичні логіни: `demo_admin`, `demo_reception_1`, `demo_doctor_01`; для навчальних користувачів необхідно задати власний пароль за інструкцією розгортання. Не використовуйте ці облікові дані в основному чи production-середовищі. SQL-скрипт повторно не запускайте. Параметр підключення встановлює транзакції лише для читання; для окремих автоматичних тестів потрібна ізольована тестова БД.

## Модуль пацієнтів: запуск із дозволом на запис

Окрема `medical_center_dev` створена та одноразово наповнена синтетичними даними. Вона не є основною чи `medical_center_demo`. Для запуску в новій оболонці з JDK 27:

```sh
cd /Users/margokyian/IdeaProjects/medical-center
docker compose up -d --wait db
set -a
source .env
set +a
export DB_URL='jdbc:postgresql://localhost:5432/medical_center_dev'
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

Відкрийте `http://localhost:8080/patients` після входу як `demo_admin` або `demo_reception_1`. `demo_doctor_01` не має доступу до загального реєстру. Для навчальних користувачів задайте власний пароль за інструкцією розгортання; демонстраційні облікові дані не призначено для production. Повторно SQL-сценарій не запускайте. У dev-базі збережено синтетичний запис для перевірки.

REST API: `GET /api/patients` (параметри `cardNumber`, `lastName`, `active`, `page`, `size`, `sort`, `descending`), `GET /api/patients/{id}`, `POST /api/patients`, `PUT /api/patients/{id}`, `PATCH /api/patients/{id}/archive` і `PATCH /api/patients/{id}/restore`. Потрібна сесія ADMIN або RECEPTIONIST; для POST, PUT, PATCH також потрібний чинний CSRF-токен. Максимальний розмір сторінки — 100. Дозволені поля сортування: `id`, `cardNumber`, `lastName`, `firstName`, `birthDate`, `phone`, `active`, `createdAt`.

## Адміністративні довідники

ADMIN може відкрити `/users`, `/doctors`, `/specialties` і `/services`. RECEPTIONIST переглядає спеціальності та активні каталоги лікарів і послуг. На вкладці «Медичні послуги» профілю лікаря ADMIN може призначити або повторно активувати послугу. Нові логіни й паролі перевіряються сервером; логін після створення не змінюється. Зміни виконуються лише в тій БД, яку задано `DB_URL`.

REST-ресурси: `/api/users`, `/api/specialties`, `/api/doctors`, `/api/services`, `/api/doctors/{doctorId}/services`. Колекції підтримують параметри `page`, `size`, дозволений `sort` і `descending`; максимальний розмір сторінки — 100. Авторизація, поточна активність облікового запису та CSRF перевіряються сервером. Приклади доступних операцій: POST створює запис, PUT редагує, PATCH `/active` змінює активність, а PATCH `/api/users/{id}/role` змінює роль. DELETE не надається.

## SQL-перевірки

Після міграцій на ізольованій навчальній БД:

```sh
docker compose exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1' < scripts/sql/verify_schema.sql
docker compose exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1' < scripts/sql/verify_constraints.sql
```

Обидва файли наявні; verify_constraints.sql скопійовано з оригінального архіву.
Він перевіряє SQLSTATE/назви обмежень і відкочує тестові рядки; identity-послідовності
можуть отримати пропуски після ROLLBACK. Запускати тільки в навчальній БД.
Каталожний сценарій не замінює поведінкових SQL-тестів.

## Демонстраційні дані

Історичний оригінал demo_data.sql зберігається локально незмінним і не публікується. У репозиторії є самодостатній `demo_data_corrected.sql` без фіксованих облікових даних; запускайте його через `scripts/init-training.py`, який запитує пароль під час ініціалізації. Існуючі бази повторно не наповнюйте.
Лише після успішних міграцій у **окремій** локальній демонстраційній БД,
де ще немає предметних даних (крім довідників V5), перевірте передумови скрипту
та виконайте `python3 scripts/init-training.py demo --project medical-center --confirm-empty-training-db`. Не запускайте повторно.
Не використовуйте автоматичне наповнення під час старту застосунку.

Очікування після наповнення: 3 ролі, 15 користувачів, 7 спеціальностей,
12 лікарів, 100 пацієнтів, 20 послуг, 36 doctor_services, 240 графіків,
500 прийомів, 350 медичних записів. Це вимоги, а не фактичні результати.
Перевірте кількості, часові конфлікти, допустимі doctor_services та наявність
медичного запису в кожного COMPLETED. Усі дані мають бути синтетичними.

## Подальші етапи

Десять entities, DoctorServiceId, три enums і десять Spring Data JPA репозиторіїв
реалізовано та перевірено. Предметні сервіси та функціональні модулі виконуються за окремими завданнями.
Бізнес-правила зафіксовано в
[business-rules.md](docs/development/business-rules.md), модель — у
[relational-model.md](docs/database/relational-model.md).
Підготовку до локального розгортання описано в [deployment-guide.md](docs/development/deployment-guide.md).

## Git

Репозиторій локальний; коміти та push не виконано. Рекомендована послідовність
у міру фактичної реалізації:

- chore: initialize medical center project
- feat: integrate PostgreSQL and Flyway migrations
- test: verify database constraints
- feat: implement Hibernate domain entities
- feat: add Spring Data JPA repositories
- docs: document project setup

## Робочі графіки лікарів

Сторінка `/schedules` показує тиждень у локальному часі клініки `Europe/Kyiv`. ADMIN створює, редагує та видаляє вільні інтервали; RECEPTIONIST переглядає графіки, DOCTOR — лише власний. Графік не можна змінити так, щоб захищений прийом вийшов за межі одного інтервалу. Неоднозначні й неіснуючі години переходу часу відхиляються.

REST: `GET /api/schedules?doctorId=…&from=YYYY-MM-DD&to=YYYY-MM-DD`, `GET /api/schedules/{id}`, `POST /api/schedules`, `PUT /api/schedules/{id}`, `DELETE /api/schedules/{id}`. У POST/PUT передаються `doctorId`, `workDate`, `startTime`, `endTime`; максимальна вибірка — 31 день. Мутації потребують ролі ADMIN, сесії та CSRF. Протокол блокування для майбутнього бронювання описано в [бізнес-правилах](docs/development/business-rules.md).

## Прийоми

`/appointments` надає тижневий календар та список; реєстратор і адміністратор записують і переносять прийоми, фіксують прибуття, неявку та скасування. Лікар бачить власні прийоми, розпочинає консультацію та завершує її зі створенням медичного запису.

REST використовує сесію та CSRF: `GET /api/appointments`, `GET /api/appointments/{id}`, `GET /api/appointments/availability`, `POST /api/appointments` і `PATCH /api/appointments/{id}/{reschedule|cancel|arrive|no-show|start}`. Створення приймає `patientId`, `doctorId`, `serviceId`, `start` як локальний `YYYY-MM-DDTHH:mm:ss[.ffffff]` у Europe/Kyiv та необов'язкове `notes`; перенесення — `start`, скасування — непорожній `reason`. Availability приймає `doctorId`, `serviceId`, `patientId`, `date`; відповіді є пропозиціями, а не резервуванням. Для списку доступні `doctorId`, `patientId`, `serviceId`, `status`, `from`, `to`, `page`, `size`, `sort`, `descending`; `from` включно, `to` виключно, часові фільтри — UTC Instant. Максимум сторінки — 100.

Протокол блокувань і переходи статусів описані в [бізнес-правилах](docs/development/business-rules.md). Для повного запуску тестів проти ізольованої PostgreSQL-бази використовуйте `./mvnw -Dspring.test.context.cache.maxSize=8 clean verify` із `DB_URL`, `DB_USER`, `DB_PASSWORD`, що вказують на окрему тестову БД, і JDK 27. Кеш обмежується лише для тестового запуску, щоб не перевищити ліміт з'єднань PostgreSQL.

## Медичні записи та історія

Лікар завершує власний прийом зі статусом «На консультації» через форму з обов'язковими результатами обстеження та підтвердженням. Після завершення запис доступний лише для читання на `/medical-records`; пошук обмежується власними записами лікаря. ADMIN і RECEPTIONIST мають лише адміністративну історію відвідувань на сторінці пацієнта — без скарг, діагнозів та інших клінічних текстів.

REST для лікаря: `POST /api/appointments/{id}/complete`, `GET /api/appointments/{id}/medical-record`, `GET /api/medical-records`, `GET /api/medical-records/{id}`. Пошук підтримує `patientId`, UTC `from`, `to` (виключно), `page`, `size`. Тіло завершення: `complaints`, `anamnesis`, обов'язкове непорожнє `examinationResults`, `diagnosis`, `recommendations`, `notes`. Для ADMIN/RECEPTIONIST: `GET /api/patients/{id}/visit-history?page=0&size=20`. Усі запити працюють у сесії; запис захищений CSRF. Обмеження полів і транзакційний протокол — у [бізнес-правилах](docs/development/business-rules.md).

### Статистика

Адміністратор може відкрити `/statistics` і вибрати період не більше 366 календарних днів. Межі розраховуються за Europe/Kyiv, агрегація виконується в PostgreSQL. Вартість завершених прийомів є сумою зафіксованих цін, а не надходженнями; облік платежів відсутній. Список пацієнтів без завершених відвідувань використовує всю історію. Опис Q01–Q10 і контрольні приклади: [інформаційно-пошукові запити](docs/database/information-retrieval-queries.md).

Редизайн № 15.2 проходить окрему перевірку. [Поточний стан перевірки UI/UX](docs/development/ui-ux-verification.md).
