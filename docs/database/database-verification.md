# Фактична перевірка PostgreSQL — 2026-12-02

**Етап 1 завершено:** PostgreSQL 17.12, Flyway V1–V5, SQL-тести й окрема demo-БД перевірені. Нижче наведено фактичні результати; попередній стан збережено далі як історію.

- Compose: medical-center-db-1 healthy, postgres:17-alpine; окремі бази medical_center і medical_center_demo.
- Flyway: V1–V5 success=true; повторний запуск: `Schema "public" is up to date. No migration necessary.`
- verify_schema.sql: 10 таблиць, 72 атрибути, 10 PK, 10 FK, 7 UNIQUE, 24 CHECK, 3 EXCLUDE, 10 додаткових B-tree індексів, 3 VIEW, btree_gist і складені ключі підтверджено.
- verify_constraints.sql: 20 негативних перевірок та суміжні інтервали, незмінність історичної ціни, посилальна цілісність і представлення пройшли; тестові записи відкочені.
- Demo: roles 3, users 15, specialties 7, doctors 12, patients 100, medical_services 20, doctor_services 36, doctor_schedules 240, appointments 500, medical_records 350. Перевірено відсутність часових конфліктів, неприпустимих пар та медзаписів для скасувань, наявність записів для завершених прийомів і відповідність графіку.
- report_queries.sql завершено успішно: приклад Q-08 — погоджена вартість завершених прийомів 225950.00; це не виручка. Статуси: COMPLETED 350, NO_SHOW 30, CANCELLED 20, SCHEDULED 100. Це синтетичні дані.
- Оригінальний demo_data.sql завершився помилкою неоднозначного `n`; транзакція відкотилася. У demo_data_corrected.sql кваліфіковано series.n; після цього скрипт успішно виконано один раз. Оригінали дев’яти файлів зберегли контрольні суми.
- Перший запуск executable JAR не пройшов: Vaadin dev server відсутній. Додано optional vaadin-dev; успішні запуски виконано через `spring-boot:run`. Production JAR вимагає окремої підготовки frontend bundle і повторної перевірки; це не підтверджено цим етапом.

## Історія попередньої перевірки

# Перевірка бази даних Medical Center — завдання № 02

Дата: 2026-12-02, Europe/Berlin. **Перший етап не завершено.**
Статичні результати нижче не є результатами роботи PostgreSQL.

## Середовище та фактична версія PostgreSQL

Docker Engine 29.1.2 доступний. Контейнер Medical Center не створено; інші
лабораторні контейнери не використовувалися й не змінювалися. Версію PostgreSQL
на сервері не встановлено; цільовий image — postgres:17-alpine.
.env відсутній, DB_PASSWORD не експортовано. Команда
`docker compose up -d --wait db` завершилася з exit 1:

```text
required variable DB_PASSWORD is missing a value: Set DB_PASSWORD in your local environment
```

Це блокер конфігурації, а не відмова Docker Engine. Потрібно задати пароль локально,
не надсилати його в чат і не записувати в Git/звіт.

## Походження та цілісність SQL

Архів: ~/Downloads/medical_center_sql_flyway.zip.
SHA-256 архіву: `60d1df316987bd5457e91b02e9d8b706b31ac343dc99e6f30ef7b9ebe6fcd222`.
ZIP CRC: testzip() → None (помилок не виявлено).
Архів розпаковано у тимчасовий каталог із перевіркою виходу шляхів за його межі.
9 SQL-файлів скопійовано без змін; `shasum -a 256 -c docs/database/sql-checksums.sha256`
повернув OK для кожного. Консолідований лістинг містить усі V1–V5 дослівно.
medical_center_full.sql не виконувався й не доданий до Flyway locations.

## Статична структура SQL та зіставлення з ER

| Таблиця у V1 | Атрибути |
|---|---:|
| roles | 3 |
| users | 6 |
| patients | 12 |
| specialties | 3 |
| doctors | 11 |
| medical_services | 6 |
| doctor_services | 3 |
| doctor_schedules | 5 |
| appointments | 13 |
| medical_records | 10 |
| Разом | 72 |

Статично нараховано 10 PK, 10 FK, 7 UNIQUE, 24 CHECK, 3 EXCLUDE,
10 додаткових B-tree індексів і 3 VIEW. Це кількість декларацій у SQL,
**не результат запиту до системних каталогів PostgreSQL**.

VIEW у V4: v_appointment_schedule, v_patient_visit_history, v_doctor_statistics.
Назви полів і nullability зіставлено з наявною SVG ER-моделлю; розбіжностей не виявлено.
V1 створює батьківські таблиці до залежних. doctor_services має PK (doctor_id,service_id),
appointments — єдиний складений FK на цю пару. V2 створює btree_gist до EXCLUDE.
Діапазони [) допускають суміжні інтервали; CANCELLED/NO_SHOW не блокують час прийомів.
У V3 — індекси поза автоматичними PK/UNIQUE/EXCLUDE. V5 містить 3 ролі та 7 спеціальностей.
Технічних помилок, що потребують редагування вихідних міграцій, статично не виявлено.
Парсинг і виконання SQL PostgreSQL-сервером ще не підтверджено.

## Maven та Flyway

Maven 3.9.11 + OpenJDK 27.0.1.1: verify → BUILD SUCCESS; JAR містить V1–V5.
No tests to run: Java-тестів у каркасі немає. Це не доказ запуску БД.
Flyway ще не запускався, flyway_schema_history не прочитано;
success=true для V1–V5 не підтверджено, повторний запуск не перевірено.
Hibernate ddl-auto=validate залишено; entities у межах завдання не створювалися.

## Фактичні SQL-тести

| Сценарій | Стан |
|---|---|
| verify_schema.sql: каталог, btree_gist, V1–V5, складені ключі | Не виконано |
| verify_constraints.sql: 20 очікуваних помилок за SQLSTATE/назвою constraint | Не виконано |
| Суміжні графіки та прийоми | Не виконано |
| CANCELLED/NO_SHOW не блокують інтервали | Не виконано |
| Історична ціна не змінюється зі зміною каталогу | Не виконано |
| Три EXCLUDE та складений FK | Не виконано |
| Посилальна цілісність і звітні VIEW | Не виконано |

Оригінальний verify_constraints.sql збережено. Він створює тестові дані в транзакції
та завершує ROLLBACK; identity-послідовності можуть отримати пропуски.
Каталожний verify_schema.sql не видалявся та не підміняє поведінкові тести.

## Демонстраційна БД та інформаційно-пошукові запити

Окрему demo-БД поки не створено. demo_data.sql і report_queries.sql не виконувалися.
Очікувані, але **не фактичні**, кількості: roles 3, users 15, specialties 7,
doctors 12, patients 100, medical_services 20, doctor_services 36,
doctor_schedules 240, appointments 500, medical_records 350.
Скрипт містить перевірку порожніх предметних таблиць і синтетичні дані.
Основна БД не наповнювалася. Демопароль і bcrypt-хеш у вихідному скрипті явно
навчальні; вони не є локальним DB_PASSWORD і не змінювалися для збереження оригіналу.

report_queries.sql містить Q-01–Q-10: пошук пацієнтів, лікарі за спеціальністю,
послуги лікаря, денний розклад, історія пацієнта, статистика лікарів,
популярні послуги, погоджена вартість завершених прийомів, пацієнти без завершених
відвідувань, прийоми за місяцем/статусом; також EXPLAIN (ANALYZE, BUFFERS).
Прикладів фактичних результатів та вимірів немає, оскільки запити не виконані.

## Конфігурації та способи усунення проблем

Конфігурації архіву зіставлено з проєктними, не перезаписано:
postgres уже має потрібні DB_* / Flyway / validate / UTC; open-in-view=false
успадковується з application.yml. Проєкт додатково перевіряє відсутні locations.
H2 залишається тестовим in-memory; DB_CLOSE_DELAY=-1 з архіву не потрібен.
Compose уже містить postgres:17-alpine, localhost, volume, healthcheck і UTC.
Додавання compose.postgres.yaml створило б зайвий варіант запуску, тому його не копіювали.

JDK 27 на початку не було: отримано офіційний OpenJDK 27.0.1.1 з jdk.java.net,
перевірено SHA-256 дистрибутива та налаштовано JAVA_HOME лише для команд сеансу.
Системний JDK 26 не змінено. Тимчасовий JDK може бути очищений ОС.
Залишилося налаштувати .env/DB_PASSWORD, виконати запуск, V1–V5, обидва SQL-тести,
повторний старт, а потім окрему demo-БД і звітні запити. Після завершення етапу 1
зупинитися; етап 2 потребує окремого погодження.
