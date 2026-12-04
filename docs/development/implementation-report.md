# Завдання № 05.4 — фінальна перевірка репозиторіїв

2026-12-02. READY WITH MINOR ISSUES. Перевірено 10 JpaRepository, створено
RepositoryFetchPlanPostgresTest із 6 тестами Hibernate statistics і звіт
[repository-verification.md](repository-verification.md). Для перевірених сторінок
із двома рядками отримано 2 SQL statements (сторінка + count), додаткових запитів
на передбачені асоціації не було. Це не гарантія для всіх майбутніх сценаріїв.

Maven clean verify: BUILD SUCCESS, PostgreSQL 17.12, Hibernate validate; 227 тестів,
0 failures/errors/skipped. Чотири окремі JVM UTC, Europe/Berlin, Europe/Kyiv,
America/New_York: кожна 34/34 актуальних часових тестів, включно зі статусами.
V1–V5 SHA-256 OK; git diff --check OK. Production-код, SQL і залежності не змінено;
основну/demo БД не змінено, commit/push не виконано, 06 не розпочато.

---

# Завдання № 05.3 — репозиторії прийомів і медичних записів

2026-12-02. Створено AppointmentRepository, MedicalRecordRepository,
AppointmentRepositoryPostgresTest, MedicalRecordRepositoryPostgresTest та
AppointmentRepositoryFixtures. Загалом 10 JpaRepository. Derived queries і
параметризований JPQL підтримують пацієнта, лікаря, послугу, статус, [from,to),
перетин, історію та conflict checks із виключенням поточного ID. Enum-константи
типізовані; CANCELLED/NO_SHOW не блокують, решта чотири статуси блокують.
EntityGraph завантажує patient/doctorService/doctor/medicalService, не createdBy;
тести підтверджують граф і коректний count запитів.

Виклик сторінкових методів повинен передавати детермінований Pageable Sort:
`startAt, id` для прийомів та `appointment.startAt, id` для медичних записів.
Для інтервалів використовуються Instant із мікросекундною точністю, вхідні межі
мають бути коректними; конвертація Europe/Kyiv і валідація — сервісний шар.
Методи doctorId для медичних записів не є авторизацією. SELECT-конфлікт не
захищає від гонки: остаточний бар’єр — PostgreSQL EXCLUDE та майбутні транзакції.

Maven clean verify, JDK 27, PostgreSQL 17.12 medical_center_entity_test:
BUILD SUCCESS, 221 тест, 0 failures, 0 errors, 0 skipped; з них 26 тестових
випадків AppointmentRepository і 10 MedicalRecordRepository; попередні 185 пройшли.
Hibernate ddl-auto=validate успішна. Окремі JVM UTC і Europe/Berlin: кожна 32/32
тести попередньої версії набору 05.3, що включала всі перевірки Instant і медичних
записів; після цього додано 4 параметризовані перевірки статусів і повний verify
повторно пройшов. Час у БД порівняно через JDBC OffsetDateTime незалежно від ORM.
Міграції V1–V5 SHA-256 OK; git diff --check OK. Сутності, залежності, основна і
demo БД не змінені; commit/push не виконано. Завдання 05.4 не розпочато.

---

# Завдання № 05.2 — репозиторії лікарів, послуг і графіків

2026-12-02. Створено DoctorRepository, MedicalServiceRepository,
DoctorServiceRepository і DoctorScheduleRepository; загалом 8 JpaRepository.
Створено 4 окремі інтеграційні тестові класи та DoctorRepositoryFixtures.
Лікарські списки використовують EntityGraph для specialty; тест підтверджує,
що user не завантажується. Активні комбінації фільтрують активність лікаря,
послуги й зв’язку; не стверджується їхня доступність на конкретний час.
Виклики сторінок приймають Pageable: caller має передавати детермінований Sort
із id останнім критерієм; тести включають однакові значення сортування.

Виявлено регресію: derived запити порівняння LocalTime у JVM Europe/Berlin з
hibernate.jdbc.time_zone=UTC зсували параметри, хоча LocalTime mapping стовпців
зберігався правильно. Початковий запуск виявив 4 помилкові результати із 185 тестів.
У двох методах інтервалів застосовано параметризований JPQL із Spring Data SpEL,
що передає ISO LocalTime рядком і приводить параметр `cast(... as LocalTime)`
на стороні БД; часові зміщення вручну не додаються. Перевірено на PostgreSQL
17.12 у JVM UTC і Europe/Berlin окремо: по 8 тестів, 0 failures/errors/skipped,
ZoneId перевірявся за `test.expectedZone`. Валідація не-null, точності і порядку
вхідного інтервалу, виключення власного графіка при редагуванні й синхронізація
конкурентних операцій належать сервісному шару. Репозиторій не гарантує
правильність результату для некоректного інтервалу або некоректного null.

JDK 27.0.1.1, PostgreSQL 17.12 `medical_center_entity_test`: Maven clean verify
BUILD SUCCESS, 185 тестів, 0 failures, 0 errors, 0 skipped; нові тести Doctor 7,
MedicalService 5, DoctorService 7, DoctorSchedule 8 = 27. Попередні 158 пройшли.
Hibernate ddl-auto=validate успішна, усі методи ініціалізовані Spring.
Першу спробу тестової компіляції виправлено: JDBC getObject(LocalTime.class)
замість нетипізованого JPA native getSingleResult. Попереднє діагностичне
падіння 4 тестів після компіляції не приховується; фінальні повторні тести пройшли.

V1–V5 SHA-256 OK; git diff --check OK. Сутності, міграції, основна/demo БД і
версії залежностей не змінено. Commit/push не виконано; 05.3 не розпочато.

---

# Завдання № 05.1 — базові Spring Data JPA репозиторії

2026-12-02. Створено RoleRepository, UserRepository, SpecialtyRepository,
PatientRepository та чотири окремі PostgreSQL тестові класи зі спільною тестовою
основою. Репозиторії мають лише запитані derived queries і успадковані JpaRepository
методи; UserRepository.findByUsername використовує @EntityGraph(role). Нормалізація
логіна не реалізована в репозиторії і залишається завданням сервісу.

`./mvnw clean verify` на OpenJDK 27.0.1.1 і PostgreSQL 17.12,
medical_center_entity_test — BUILD SUCCESS; Hibernate schema validation успішна.
Surefire: **158 тестів, 0 failures, 0 errors, 0 skipped**; нові репозиторні тести:
Role 2, User 6, Specialty 4, Patient 10 = 22; попередні 136 також пройшли.
Перевірено всі три ролі, lookup/existence, відсутні значення, EntityGraph після
від’єднання, активних/архівованих, PostgreSQL-пагінацію і сортування, запис після
flush/clear, українські прізвища без урахування регістру, буквальне екранування
`%` та `_`. Тестова БД locale/ctype en_US.utf8; поведінка інших collation окремо
не перевірена. Під час спроби `current_setting('lc_collate')` сервер повернув
unrecognized configuration parameter; locale успішно прочитано з pg_database.

Міграції V1–V5 SHA-256 OK; git diff --check без помилок. Сутності і залежності
не змінювалися, основна та demo БД не використовувалися. Стандартні успадковані
методи JpaRepository, включно з видаленням, не перевизначалися і не експонуються
через REST; бізнес-політика видалення належатиме сервісному шару. Попередження
Mockito/JDK щодо dynamic agent залишається. Commit/push не виконано; 05.2 не розпочато.

---

# Завдання № 04.8 — повторний аудит Hibernate

2026-12-02. Статус READY WITH MINOR ISSUES; докладна матриця усунення проблем,
обмеження та рекомендації: [hibernate-final-audit.md](hibernate-final-audit.md).
H1 і M2 усунено в погоджених межах ORM; M1 частково усунено, L1/I1 залишаються
неблокувальними. Повторний `./mvnw clean verify`: 136 успішних, 0 провалених,
0 пропущених; PostgreSQL 17.12, JDK 27, Hibernate schema validation успішна.
Чотири окремі JVM UTC/Berlin/Kyiv/New_York: кожна 37 успішних, 0 помилок.
V1–V5 SHA-256 OK, git diff --check OK. Production-код і схема не змінювалися;
репозиторії та завдання № 05 не розпочато.

---

# Завдання № 04.7 — розширена перевірка Hibernate mapping

2026-12-02. Створено незалежний контракт 72 стовпців,
EntityMappingContractPostgresTest (8 тестів) і матрицю
[entity-mapping-verification.md](../database/entity-mapping-verification.md).
Порівняно PostgreSQL information_schema/pg_constraint, JPA metamodel, reflection та
Hibernate EntityPersister; перевірено PK/FK/UNIQUE, складені ключі, identity, enum,
precision і часові анотації. Фальшиві metadata доводять виявлення type/length/
nullability/precision. Автоматичні межі (зокрема effective Hibernate nullability
та length для кожного поля) задокументовано; ручна звірка виконана.

Maven clean verify на JDK 27 і PostgreSQL 17.12 — BUILD SUCCESS: 136 тестів,
0 failures, 0 errors, 0 skipped; Hibernate validate успішна. Production-код і
міграції не змінювались. Контрольні суми V1–V5 та git diff --check перевірено.
Failsafe не налаштовано, PostgreSQL тести виконані Surefire. 04.8 не розпочато.

---

# Завдання № 04.6.2в — системні часові мітки

2026-12-02. Додано TemporalAuditSupport з детермінованими normalize і
nondecreasingUpdate; callbacks User, Patient, Appointment і MedicalRecord
використовують мікросекунди. Для Appointment/MedicalRecord при UPDATE обирається
max(normalizedNow, previousUpdatedAt, createdAt), без штучного приросту.
createdAt незмінний через ORM mapping, публічних setter для timestamps немає.

TemporalAuditSupportTest: 7 модульних тестів; AuditTimestampsPostgresTest: 7
PostgreSQL-тестів, зокрема контрольований майбутній updated_at у кожній з двох
сутностей. Maven clean verify на JDK 27/PostgreSQL 17.12: BUILD SUCCESS;
128 тестів, 0 failures, 0 errors, 0 skipped. Hibernate schema validation пройшла.
Контракт діє для звичайних ORM updates актуального стану, а не для прямих SQL,
JDBC, bulk JPQL або конкурентних змін застарілих сутностей. Детальніше:
[temporal-precision-contract.md](temporal-precision-contract.md).
V1–V5 SHA-256 OK, git diff --check без помилок; основна/demo БД не змінені.
Попередження Mockito/JDK dynamic agent лишається; завдання 04.7 не розпочато.

---

# Завдання № 04.6.2б — контракт точності часу

2026-12-02. Додано SecondPrecision/MicrosecondPrecision та їхні валідатори;
DoctorSchedule.startTime/endTime допускають секунди, Appointment.startAt/endAt —
мікросекунди. Значення з надлишковою точністю відхиляються Bean Validation;
@NotNull визначає обов’язковість. createdAt/updatedAt і LocalTime JDBC mapping не змінено.
Оновлено дослідницький тест Hibernate; SQL/JDBC CAST та історичний звіт збережено.

Maven clean verify на JDK 27 і PostgreSQL 17.12 — BUILD SUCCESS: 114 тестів,
0 failures, 0 errors, 0 skipped. Включено 20 модульних перевірок валідаторів,
9 PostgreSQL INSERT/UPDATE тестів, регресії mapping і попередні тести.
Hibernate schema validation успішна; V1–V5 SHA-256 OK; git diff --check OK.
Прямі SQL/JDBC та bulk updates обходять Bean Validation. Докладніше:
[temporal-precision-contract.md](temporal-precision-contract.md).
Commit/push не виконано; завдання 04.6.2в не розпочато.

---

# Завдання № 04.6.2а — LocalTime без зсуву

2026-12-02. DoctorSchedule.startTime/endTime використовують локальний
@JdbcTypeCode(SqlTypes.LOCAL_TIME), TIME(0) і hibernate.jdbc.time_zone=UTC збережені.
В окремих JVM UTC, Europe/Berlin, Europe/Kyiv, America/New_York — по 37/37
тестів успішно; Hibernate/JDBC/SQL значення до секунди збігаються. Повний Maven
verify — 85/85, schema validation успішна, V1–V5 SHA-256 OK, git diff --check OK.
Історичні вимірювання збережено; поточний TemporalPrecisionPostgresTest оновлено.
Основна БД: 0 графіків; demo: 240, початково засіяні SQL, provenance окремих змін
не зберігається. Масових оновлень не виконувалось. Дробова точність і updatedAt —
за межами завдання. Деталі: [local-time-mapping-fix.md](local-time-mapping-fix.md).

---

# Завдання № 04.6.1 — дослідження точності часу

2026-12-02. Додано TemporalPrecisionPostgresTest і temporal-precision-report.md.
`./mvnw verify` на JDK 27 / PostgreSQL 17.12 — BUILD SUCCESS, 73 тести, 0 failures,
0 errors, 0 skipped. Виміряно шість LocalTime, п’ять Instant та lifecycle timestamps.
Виявлено розбіжність TIME/JPA з JDBC/SQL за умов JVM Europe/Berlin і Hibernate UTC;
при 23:59:59.999999999 ORM повертає 00:00 того самого work_date. На половині
мікросекунди SQL CAST тексту та JDBC/ORM дали різні результати. Перший дослідницький
запуск мав шість помилок через неправильні припущення; нові перевірки фіксують
реально різні значення окремо. Докладні таблиці й межі висновків:
[temporal-precision-report.md](temporal-precision-report.md). Production-код,
міграції та залежності не змінювалися; тестова база ізольована.

---

# Завдання № 04.5 — технічний аудит Hibernate

2026-12-02. Статус **NOT READY**: виявлено HIGH-ризик округлення вхідного часу
PostgreSQL TIME(0)/TIMESTAMPTZ без явного контракту точності; для підтвердження
поведінки драйвера потрібні JPA round-trip тести. Також зафіксовано MEDIUM:
тест 72 колонок звіряє назви, але не всі властивості; updatedAt може зменшитись
при зсуві годинника. Перелік з доказами, наслідками та рекомендаціями:
[hibernate-audit.md](hibernate-audit.md). Код у рамках аудиту не змінено.

Maven `clean verify` на OpenJDK 27.0.1.1 і ізольованій PostgreSQL 17.12:
BUILD SUCCESS, 61 тест, 0 failures, 0 errors, 0 skipped; Hibernate validate успішна.
Surefire XML перевірено, Failsafe відсутній. V1–V5 SHA-256 OK; git diff --check OK.
Mockito dynamic-agent warning задокументовано без зміни залежностей.
Коміт/push і зміни основної/demo БД не виконувалися.

---

# Завдання № 04.4 — Appointment та MedicalRecord

2026-12-02. Створено Appointment.java, MedicalRecord.java, AppointmentStatus.java,
AppointmentPostgresTest.java, MedicalRecordPostgresTest.java, AppointmentTestSupport.java
і EntityColumnCoveragePostgresTest.java. Інші сутності й міграції не змінено.
Appointment → DoctorService має @JoinColumns зі складеним FK; MedicalRecord → Appointment
має @OneToOne. ENUM — VARCHAR через EnumType.STRING та JdbcTypeCode; TEXT — без @Lob,
вартість BigDecimal NUMERIC(10,2). Lifecycle callbacks заповнюють createdAt/updatedAt,
createdAt не оновлюється; початковий статус SCHEDULED.

Перевірка 10 Entity через JPA metamodel і аналіз їх Column/JoinColumn/EmbeddedId
порівняно з information_schema.columns у PostgreSQL підтвердила 72 імені стовпців.
Hibernate ddl-auto=validate успішна для PostgreSQL 17.12 medical_center_entity_test.
JDK 27.0.1.1 Maven verify — BUILD SUCCESS: 61 тест, 61 успішний, 0 failures,
0 errors, 0 skipped. Перевірено складений FK, шість статусів, NUMERIC, Instant,
TEXT, timestamps, UNIQUE/FK/NOT NULL/CHECK/EXCLUDE, суміжні інтервали та всі
попередні тести; негативні сценарії виконують SQL в ізольованих транзакціях і
перевіряють SQLSTATE та, коли доступна, назву обмеження. Основна і demo БД не змінені.

SHA-256 V1–V5: OK; git diff --check: без помилок. Попередження Mockito/JDK про
динамічний агент залишається; залежності не змінено. Перевірки статусних переходів,
авторства та графіків — майбутня сервісна логіка. Репозиторії, сервіси, REST і UI
не створено. Commit/push не виконано. Завдання № 04.4 завершено.

---

# Завдання № 04.3 — DoctorService та складений ключ

2026-12-02. Створено DoctorServiceId та DoctorService, окремі DoctorServiceIdTest
і DoctorServicePostgresTest. DoctorServiceId — Serializable @Embeddable, value equality
за обома Long-полями, без публічних засобів зміни; DoctorService використовує
@EmbeddedId і два @MapsId, зв’язки LAZY, початкове active=true. Конструктор вимагає
вже наявних ідентифікаторів батьківських сутностей. Заміна зв’язків та ID через
публічний API не передбачена; join-колонки не оновлюються.

Перевірено Hibernate ORM 7.4.15.Final і Jakarta Persistence API 3.2.0; джерела:
https://docs.hibernate.org/orm/7.4/userguide/html_single/ (документація лінії 7.4,
доступна редакція 7.4.17.Final),
https://jakarta.ee/specifications/persistence/3.2/apidocs/jakarta.persistence/jakarta/persistence/MapsId.html
та https://jakarta.ee/specifications/persistence/3.2/apidocs/jakarta.persistence/jakarta/persistence/EmbeddedId.html.

Maven verify з JDK 27.0.1.1 — BUILD SUCCESS, 27 тестів: 27 успішних,
0 провалених, 0 пропущених. Із них 12 PostgreSQL-тестів DoctorService,
3 unit-тести ID, 12 попередніх. PostgreSQL 17.12 medical_center_entity_test;
Hibernate ddl-auto=validate успішна. Перевірено збереження, читання за складеним
ключем, обидва зв’язки, active, множинні призначення, деактивацію, помилки
23505/23503 і конкретні PK/FK через JDBC; кожен тест відкочується окремо.
Перевірено SHA-256 V1–V5: OK; git diff --check: без помилок. Всього 8 @Entity.
Попередження Mockito/JDK про dynamic agent залишилося, версії не змінювалися.
Основна та demo БД не використовувалися, commit/push не виконано; 04.4 не розпочато.

---

# Завдання № 04.2 — лікарі, послуги та графіки

2026-12-02. Створено Doctor.java, MedicalService.java, DoctorSchedule.java;
додано DoctorEntitiesPostgresTest.java з 11 окремими @Test. Загалом 7 сутностей.
Застосовано Bean Validation для обов’язкових значень, розмірів і ціни/тривалості;
обмеження БД перевірено окремими SQL-запитами у транзакціях тестів.

PostgreSQL 17.12, ізольована medical_center_entity_test; профіль postgres,
Flyway validate та Hibernate ddl-auto=validate успішні. Maven verify з JDK 27.0.1.1:
BUILD SUCCESS; виконано 12 тестів (11 нових і 1 наявний), успішних 12,
провалених 0, пропущених 0. Перевірено doctor/user/specialty, NUMERIC(10,2),
TEXT, DATE, TIME(0), значення active, унікальність, CHECK та EXCLUDE;
негативні тести перевіряють DataIntegrityViolationException, SQLSTATE та ім’я
обмеження. Кожен тест відкочується. Основна і демонстраційна бази не змінювалися.

V1–V5 перевірені SHA-256 — усі OK; git diff --check — без помилок.
Попередні сутності не змінювалися, нових репозиторіїв чи інших сутностей немає.
Попередження Mockito/JDK про завантаження агента залишилося; тестам не завадило.
Коміт/push не виконано. Завдання № 04.3 не розпочато.

---

# Завдання № 04.1 — базові Hibernate-сутності

2026-12-02. Створено Role, User, Specialty, Patient та UserRole, Gender;
додано EntityPostgresTest. Міграції V1–V5 не змінено: SHA-256 перевірено.
PostgreSQL 17.12 healthy, JDK 27.0.1.1. Створено ізольовану базу
medical_center_entity_test; Flyway застосував V1–V5, Hibernate ddl-auto=validate
успішно ініціалізував EntityManagerFactory. Основна і demo БД не використовувалися.

Maven verify: BUILD SUCCESS; інтеграційний тест — 1, failures 0, errors 0.
Перевірено persist/flush/clear/find, зв’язок User→Role, PostgreSQL VARCHAR enum,
LocalDate, Instant з точністю до мікросекунд, значення за замовчуванням і TEXT >255.
Spring Security не вимикалася. Тест вимагає DB_URL точно до тестової бази та
виконується в транзакції з rollback. Початкова спроба з non-web контекстом
не пройшла через залежність Vaadin від WebApplicationContext; використано MOCK.
`git diff --check` без помилок. Попередження Mockito/JDK про dynamic agent присутнє,
на результат тесту не вплинуло. Тимчасовий JDK у /tmp може бути очищений ОС.

Для повторення тесту потрібні JDK 27, PostgreSQL із окремою базою
medical_center_entity_test і змінні DB_URL, DB_USER, DB_PASSWORD; запустити
`./mvnw verify`. Не використовувати основну чи demo БД. Зупинено до № 04.2.

---

# Завдання № 02 — фінальні фактичні результати

2026-12-02: **перший етап завершено**, докладно — [database-verification.md](../database/database-verification.md). Попередні незавершені стани нижче є історичними.

SQL-архів інтегровано; усі 9 оригіналів пройшли SHA-256. Maven verify на OpenJDK 27.0.1.1 — BUILD SUCCESS (Java-тестів немає). Docker PostgreSQL 17.12 healthy. Flyway успішно застосував V1–V5 до основної та окремої demo-БД; повторний запуск основної БД нічого не мігрував. verify_schema.sql і verify_constraints.sql пройшли. Demo seed: в оригіналі неоднозначний n, виправлено в окремій копії, після відкату її виконано; verify_demo.sql і report_queries.sql пройшли. Усі очікувані кількості підтверджено. Пароль перенесено з .env.example до ігнорованого .env із правами 0600; значення шаблону очищено.

Змінено pom.xml: додано optional vaadin-dev для запуску через spring-boot:run. Перевірка executable JAR виявила відсутність Vaadin dev server; production frontend bundle і JAR-запуск лишаються окремою роботою. Сутності та UI не створено; для етапу 2 потрібне окреме погодження. Коміт/push не виконано.

---

# Завдання № 02 — поточний звіт

Дата: 2026-12-02 (Europe/Berlin). **Етап 1 не завершено: очікується локальний DB_PASSWORD.**

## 1. Стан трьох попередніх блокерів

- SQL: усунуто; архів з’явився після першого повторного аудиту й інтегрований.
- JDK 27: усунуто для цього сеансу. Системна Java лишається 26.0.2;
  Maven запущено з офіційним OpenJDK 27.0.1.1 у /tmp/medical-jdk27.
- Docker: усунуто; docker info → Server=29.1.2. Sandbox потребував доступу
  до socket поза обмеженнями; повторна перевірка підтвердила справний Engine.

## 2. Інтеграція оригінальних SQL

V1–V5 → src/main/resources/db/migration; demo_data.sql, verify_constraints.sql,
report_queries.sql → scripts/sql; medical_center_full.sql → docs/database.
Усі 9 копій SHA-256 ідентичні джерелам, ZIP CRC успішний. verify_schema.sql збережено.
Конфігурації архіву проаналізовано; чинні compose/application/POM не потребували змін.
Деталі й контрольні суми: [database-verification.md](../database/database-verification.md).

## 3. Maven build

Початкова повторна спроба на Java 26: release version 27 not supported (exit 1).
Після завантаження офіційного JDK та перевірки опублікованого SHA-256:

```sh
export JAVA_HOME=/tmp/medical-jdk27/jdk-27.0.1.1.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
java -version
javac -version
MAVEN_USER_HOME="$PWD/.mvn/user-home" ./mvnw -version
MAVEN_USER_HOME="$PWD/.mvn/user-home" ./mvnw -B -ntp -Dmaven.repo.local="$PWD/.mvn/local-repository" verify
```

```text
openjdk version "27.0.1.1" 2026-11-17
javac 27.0.1.1
Apache Maven 3.9.11
Java version: 27.0.1.1
Compiling 1 source file with javac [debug parameters release 27]
No tests to run.
BUILD SUCCESS
Total time: 22.674 s
```

Exit 0. Створено target/medical-center-0.0.1-SNAPSHOT.jar; перевірено наявність
усіх V1–V5 у BOOT-INF/classes/db/migration. Логи task-02-*.log локальні, Git їх ігнорує.
Java-тестів у поточному каркасі немає. Працездатність PostgreSQL цим не підтверджена.
Офіційне джерело JDK: https://jdk.java.net/27/;
SHA-256: ba98a8271a715587b25048096380d6d8ccfb38fb2edcd005cd40feb7e60189cc.

## 4. PostgreSQL

docker ps — немає запущених контейнерів; docker ps -a показує лише інші лабораторні
контейнери, їх не змінено. Compose 2.40.3. .env відсутній, DB_PASSWORD не експортовано.
`docker compose up -d --wait db` → exit 1, required variable DB_PASSWORD is missing a value.
Контейнер Medical Center не створено. Фактична версія PostgreSQL невідома.

## 5. Flyway

Міграції інтегровані й упаковані; застосування та повторний запуск не виконано.
flyway_schema_history не перевірено. ddl-auto=validate збережено.

## 6. Структура БД

Статично SQL відповідає очікуванням 10 таблиць / 72 атрибути / 10 PK / 10 FK /
7 UNIQUE / 24 CHECK / 3 EXCLUDE / 10 B-tree / 3 VIEW. Складені ключі збережено.
Фактичні серверні кількості не отримано. Детальне зіставлення — у звіті перевірки БД.

## 7. SQL-тести

verify_schema.sql та оригінальний verify_constraints.sql не виконувалися:
немає налаштованого PostgreSQL. Статичний огляд не зараховується як проходження.

## 8. Демонстраційне наповнення

Окрему demo-БД не створено; demo_data.sql і report_queries.sql не виконано.
Кількості записів, відсутність конфліктів і результати Q-01–Q-10 не підтверджено.

## 9. Створені й змінені файли в завданні № 02

Створено 14 файлів: 5 міграцій; 3 оригінальні скрипти; консолідований SQL;
sql-checksums.sha256; database-verification.md; docs/references.md;
2 документи нових вимог. Точний перелік і підсумок Git перевірено нижче.
Оновлено README.md, AGENTS.md, implementation-report.md, scripts/sql/README.md,
relational-model.md, business-rules.md. Версії POM, compose та application не змінено.

## 10. Виявлені проблеми

Технічних SQL-помилок статично не виявлено; потрібне реальне виконання.
Поточний блокер — DB_PASSWORD. Користувача повідомлено, пароль не генерували
замість нього, .env не створювали й не перезаписували.
Повний зміст відео недоступний; у references.md це явно зазначено.
Тимчасовий JDK треба встановити постійно або повторно налаштувати після очищення /tmp.

## 11. Git status та diff

Попередніх комітів немає; початкові 24 файли вже мали intent-to-add, тому загальний
Git diff включає попередній етап. Нові SQL/документи поки untracked.
Перевірка кандидатів Git не знайшла .env, кешів Maven, логів, backup/dump або tmp.
У demo_data.sql є відомі синтетичні credentials з оригіналу; це не реальні секрети.
Коміт/push не виконано. git diff --check без помилок на момент перевірки.

## 12. Остаточний статус

**Не завершено.** Доступна інтеграція SQL, документація й build виконані.
Потрібно налаштувати DB_PASSWORD, після чого виконати PostgreSQL/Flyway,
SQL-тести, повторний запуск, окреме demo-наповнення й звітні запити.
Hibernate-сутності, репозиторії, сервіси, REST та UI не створювалися.

---

# Історичний звіт попереднього етапу

Нижче збережено попередні результати; поточний стан визначає звіт № 02 вище.

# Звіт про реалізацію Medical Center

Дата: 2026-12-02 (Europe/Berlin).

## 1. Початковий стан проєкту

У /Users/margokyian/IdeaProjects були інші навчальні Maven-проєкти, але Medical Center
не було. Робочий каталог не був Git-репозиторієм. У каталозі курсової знайдено лише
Початковий_Шаблон.docx. Створено окремий medical-center без змін інших проєктів.
Батьківських AGENTS.md та проєктного AGENTS.md до створення не виявлено.
Наявного pom.xml, Java-класів, ресурсів, README чи SQL саме Medical Center не було.

## 2. Виявлені проблеми

- Встановлено лише JDK 26.0.2; java_home -V не показав JDK 27.
- mvn відсутній у PATH; усунуто додаванням офіційного Maven Wrapper.
- Docker CLI наявний, але Engine недоступний: docker.sock не існує.
- psql не знайдено в PATH. Доступної ізольованої PostgreSQL БД не підтверджено.
- medical_center_sql_flyway.zip/medical_center_sql, V1–V5, demo_data.sql,
  verify_constraints.sql, report_queries.sql не знайдено у workspace, attachments,
  Downloads; також перевірено назви файлів усередині ZIP у Downloads.
- .drawio/.png відсутні; знайдено SVG/PDF у Downloads і скопійовано без змін.
- Повний зміст YouTube не прочитано: oEmbed/HTML доступні, endpoint субтитрів
  повернув порожню відповідь. TLS-перевірку не вимикали.

## 3. Виконані зміни

Створено JAR-проєкт com.medicalcenter:medical-center:0.0.1-SNAPSHOT, основний клас,
Maven Wrapper, залежності Boot/Vaadin через BOM без ручної версії Hibernate.
Boot 4 використовує starter-webmvc та starter-flyway. Додано postgres/h2 профілі,
Compose, .env.example, ignore-файли, read-only SQL-перевірку каталогу та документацію.
H2 — test scope. PostgreSQL — стандартний профіль; Hibernate validate, UTC,
Flyway fail-on-missing-locations, clean-disabled, без baseline й SQL init.
Security/CSRF не вимикали; контролерів або відкритих медичних ендпоінтів немає.
Бізнес-правила збережено окремо, а повний документ вимог — без пропусків.
Міграції не вигадували. Dockerfile повного застосунку відкладено згідно з вимогами.

## 4. Фактичні версії технологій

| Команда / джерело | Фактичний результат |
|---|---|
| java -version | Java 26.0.2, build 26.0.2+10-55 |
| javac -version | javac 26.0.2 |
| mvn -version | command not found |
| ./mvnw -version | Apache Maven 3.9.11, Java 26.0.2, aarch64 |
| docker --version | Docker 29.1.2, build 890dcca |
| docker compose version | v2.40.3-desktop.1 |
| git --version | git 2.49.0 |
| Boot parent POM | 4.2.0 фактично завантажено |
| Vaadin BOM | 25.3.7 присутня в metadata та використана Maven |
| PostgreSQL | runtime-версію не встановлено; Compose image postgres:17-alpine |

Погоджені Java 27 і Boot 4.2.0 не змінено. Документація Boot підтверджує Java 27,
а Vaadin 25.3 — Boot 4.1+. Це не замінює runtime-перевірок. Джерела наведено в sources.md.

## 5. Створені та змінені файли

Усі файли в новому проєкті; наявні сторонні проєкти не змінено.

- `.dockerignore`
- `.env.example`
- `.gitignore`
- `.mvn/wrapper/maven-wrapper.jar`
- `.mvn/wrapper/maven-wrapper.properties`
- `AGENTS.md`
- `README.md`
- `compose.yaml`
- `docs/database/medical_center_erd.pdf`
- `docs/database/medical_center_erd.svg`
- `docs/database/relational-model.md`
- `docs/development/business-rules.md`
- `docs/development/project-requirements.md`
- `docs/development/sources.md`
- `mvnw`
- `mvnw.cmd`
- `pom.xml`
- `scripts/sql/README.md`
- `scripts/sql/verify_schema.sql`
- `src/main/java/com/medicalcenter/MedicalCenterApplication.java`
- `src/main/resources/application-h2.yml`
- `src/main/resources/application-postgres.yml`
- `src/main/resources/application.yml`

- `docs/development/implementation-report.md` — цей звіт.

## 6. Результати Maven build

Команди виконано з кореня medical-center. Кеш ізольовано в ігнорованій .mvn:

```sh
MAVEN_USER_HOME="$PWD/.mvn/user-home" ./mvnw -version
MAVEN_USER_HOME="$PWD/.mvn/user-home" ./mvnw -B -ntp -Dmaven.repo.local="$PWD/.mvn/local-repository" verify
MAVEN_USER_HOME="$PWD/.mvn/user-home" ./mvnw -o -B -ntp -Dmaven.repo.local="$PWD/.mvn/local-repository" validate
```

validate: exit 0, BUILD SUCCESS. verify: exit 1 після завантаження залежностей:

```text
--- compiler:3.16.0:compile (default-compile) @ medical-center ---
Compiling 1 source file with javac [debug parameters release 27] to target/classes
BUILD FAILURE
Fatal error compiling: error: release version 27 not supported
```

Повний локальний лог: maven-build.log (ігнорується Git). Тести не починалися.
POM як XML і sh -n mvnw перевірено успішно. Розв’язання залежностей пройшло
до компіляції, але runtime-конфлікти ще не перевірені.

## 7. Результати запуску PostgreSQL

```sh
docker ps --format '{{.Names}} {{.Image}} {{.Ports}}'
```

```text
failed to connect to the docker API at unix:///Users/margokyian/.docker/run/docker.sock
connect: no such file or directory
```

PostgreSQL не запускали через недоступний Engine та відсутні SQL-джерела.
Відповідно до розділу 13 вимог зупинилися на доступній частині етапу 1.
Існуючі БД/контейнери/volumes не змінювали. Доступність btree_gist і права
мігратора не перевірено на сервері. Команда для майбутньої перевірки є в README.

```sh
DB_PASSWORD=configuration-check-only docker compose config --quiet
```

exit 0; значення є одноразовим фіктивним параметром синтаксичної перевірки,
не обліковими даними. Контейнер цією командою не створювався.

## 8. Результати Flyway

V1–V5 не отримано й не застосовано. Історію, checksum, порядок SQL, повторний
старт і відсутність повторних міграцій не перевірено. Каталог міграцій не створено
порожнім: fail-on-missing-locations повинен виявити відсутність матеріалів.

## 9. Фактична кількість таблиць, атрибутів та обмежень

Фактичні серверні значення **невідомі**, а не 0 і не успішні очікування.
SVG описує 10 сутностей/72 атрибути; це не доказ створення PostgreSQL-схеми.

| Об’єкт | Очікується | Фактично у PostgreSQL |
|---|---:|---|
| Предметні таблиці | 10 | Не перевірено |
| Атрибути | 72 | Не перевірено |
| PK / FK | 10 / 10 | Не перевірено |
| Додаткові UNIQUE | 7 | Не перевірено |
| CHECK / EXCLUDE | 24 / 3 | Не перевірено |
| Додаткові B-tree індекси | 10 | Не перевірено |
| VIEW | 3 | Не перевірено |

## 10. Результати SQL-тестів

verify_schema.sql підготовлено для PostgreSQL 17: підрахунок предметних об’єктів,
складених PK/FK, btree_gist і V1–V5. На сервері не виконувався.
verify_constraints.sql відсутній і не виконувався. Демонаповнення та перевірки
кількостей/конфліктів/завершених прийомів не проводилися. Успіх не заявляється.

## 11. Результати Hibernate schema validation

Не запускалася. Нових сутностей немає: перший етап не пройдено.
Конфігурація validate підготовлена, але не є результатом validation.

## 12. Результати інтеграційних тестів

Не виконані й поки не створені. Немає підтвердженої схеми/мappings/JDK 27.
H2 також не використовувався як заміна PostgreSQL-перевірок.

## 13. Git diff summary

Ініціалізовано локальну main без комітів і remote. Всі зміни — додавання файлів.
Для огляду нових файлів використано git add -N (лише intent-to-add),
git diff --check, git diff --stat і git status --short; коміт/push не виконано.
Підсумок diff: 24 нові файли; git diff --check — без помилок.
Копії SVG/PDF побайтово ідентичні джерелам (SHA-256 порівняно).
Maven-кеш, target, .env та логи виключені; Wrapper JAR і джерела доступні для Git.

## 14. Невирішені проблеми та обмеження

Не завершено етап 1; етап 2 не розпочато відповідно до прямої умови завдання.
Потрібні справжні SQL-файли, JDK 27 і доступний Docker/PostgreSQL.
ER .drawio/.png відсутні, хоча SVG/PDF знайдено. Повний відеоурок не опрацьовано.
Збірка неуспішна; працездатність вебзастосунку та інтеграції Security/Vaadin
не підтверджена. Подальших функціональних модулів не створювали.

## 15. Рекомендований наступний етап

Надати оригінальний medical_center_sql_flyway.zip або medical_center_sql із
V1–V5, verify_constraints.sql, demo_data.sql і report_queries.sql; за можливості
оригінали ER .drawio/.png. Налаштувати JDK 27 і запустити Docker Engine.
Далі звірити SQL з діаграмою, повідомити розбіжності до змін, виконати міграції,
каталожні та поведінкові SQL-тести й повторний запуск. Лише після успіху —
entities/repositories та PostgreSQL інтеграційні тести, без переходу до UI/CRUD.

## Завдання 06.1 — завантаження користувачів і паролі

2026-12-02. Реалізовано `UsernameNormalizer`, `MedicalUserDetailsService`, конфігурацію `DelegatingPasswordEncoder` з BCrypt cost 12 та окремі модульні й PostgreSQL-тести. Перевірено три ролі, нормалізацію, незмінність збереженого хешу, неактивного користувача, стандартний `DaoAuthenticationProvider` і сумісність із демонстраційним форматом `{bcrypt}$2y$` без виконання demo SQL. Див. [security-design.md](security-design.md) щодо Unicode, меж та джерел.

`./mvnw clean verify`: **251 виконано, 251 успішно, 0 failures, 0 errors, 0 skipped**, включно з 24 новими; ізольована PostgreSQL `medical_center_entity_test`, Hibernate schema validation успішна. SHA-256 V1–V5 збігаються; `git diff --check` чистий. Наявні попередження JVM/Maven/Mockito та контрольоване попередження BCrypt про некоректний формат у негативному тесті. Основну та демонстраційну БД, міграції, сутності й версії залежностей не змінено. Статус: **виконано**; до 06.2 не переходили.

## Завдання 06.2 — Spring Security та HTTP-автентифікація

2026-12-02. Додано `SecurityConfig`, мінімальні `LoginView` та `HomeView`, налаштування сесії та cookie, test-scope `spring-security-test`, інтеграційні тести реального фільтра і локального HTTP/HTTPS. Підключено стандартні VaadinSecurityConfigurer і DaoAuthenticationProvider до PostgreSQL-сервісу; некоректний логін тепер призводить до загальної невдалої автентифікації. Вхід, ролі, CSRF для звичайних POST, захист session fixation, вихід, очищення credentials та cookie перевірено. Подробиці й обмеження: [security-design.md](security-design.md).

`./mvnw clean verify`: **273 виконано, 273 успішно, 0 failures, 0 errors, 0 skipped**, включно з 22 новими. PostgreSQL-тести виконано на `medical_center_entity_test`; Hibernate schema validation пройшла. SHA-256 V1–V5 збігаються; `git diff --check` чистий. Стандартна Vaadin-інтеграція виключає POST login зі Spring CSRF matcher: це задокументоване обмеження, яке потребує окремого рішення для захисту від login CSRF. Повноцінний Vaadin frontend у браузері не перевірявся. Основну і демонстраційну бази, міграції, сутності та погоджені версії залежностей не змінено. Статус: **реалізовано з документованим обмеженням CSRF форми входу**; до 06.3 не переходили.

## Завдання 06.2.1 — захист від login CSRF

2026-12-02. Усунено виняток Vaadin для POST `/login`: Spring перевіряє CSRF-токен; `CsrfIndexHtmlListener` передає його штатній LoginForm у метатегах. Автоматичне налаштування CSRF Vaadin замінено явною Spring-конфігурацією з вузьким винятком для внутрішніх запитів до кореневого servlet-шляху. Перевірено відсутній, неправильний і чужий токени, неможливість обходу на `/login` та `/api/private` параметрами Vaadin, попередні сценарії входу та сесій. Локальна браузерна перевірка форми, помилки, входу, виходу й повторного входу пройшла. Деталі та межі: [login-csrf-verification.md](login-csrf-verification.md).

`./mvnw clean verify`: **282 виконано, 282 успішно, 0 failures, 0 errors, 0 skipped**; ізольована PostgreSQL, Hibernate schema validation успішна. SHA-256 V1–V5 збігаються, `git diff --check` чистий. Синтетичного користувача браузерного тесту прибрано. Статус: **виконано**; до 06.3 не переходили.

## Завдання 06.3–06.5 — рольова авторизація та кабінети

2026-12-02. Додано `CurrentUserService`, перевірку актуальних ролі та активності в HTTP-сесії, `@EnableMethodSecurity`, захищені `@PreAuthorize` методи `CabinetService`, маршрути `@RolesAllowed`, українську форму входу, `MainLayout` та три рольові кабінети із запланованими модулями. Дані й сервіси клінічних записів не реалізовано. Деактивація або зміна ролі завершує сесію на наступному запиті; паралельні операції, що вже виконуються, потребуватимуть окремого узгодження.

`./mvnw clean verify`: **288 виконано, 288 успішно, 0 failures, 0 errors, 0 skipped** на ізольованій PostgreSQL-базі, Hibernate schema validation пройшла. SHA-256 V1–V5 збігаються; `git diff --check` чистий. У браузері із синтетичною демонстраційною БД у режимі лише читання перевірено три ролі, меню, вихід і відмову у переході ADMIN → `/doctor` та DOCTOR → `/admin`. Створення чотирьох файлів скриншотів лишилося невиконаним; критерій артефактів не підтверджено. Деталі політик: [security-design.md](security-design.md).

## Завдання 07 — модуль управління пацієнтами

2026-12-02. Реалізовано вхідний і вихідний DTO, Jakarta Validation з календарною датою Europe/Kyiv, `PatientService`, обробку унікального номера картки через PostgreSQL UNIQUE, REST `PatientController` та українську Vaadin-сторінку `/patients`. Сервіс підтримує реєстрацію, читання, пошук, фільтри, серверну пагінацію, редагування, архівування та відновлення; фізичного видалення немає. Доступ ADMIN/RECEPTIONIST перевіряється на рівні HTTP, маршруту та сервісу; DOCTOR заборонений. REST використовує сесію та CSRF, сторінка — безпосередньо сервіс.

Створено окрему `medical_center_dev`, застосовано Flyway V1–V5, порожню БД одноразово наповнено виправленими синтетичними даними. У реальному браузері перевірено вхід ADMIN, сторінку пацієнтів, створення, пошук, редагування, архівування, відновлення, доступ RECEPTIONIST і відмову DOCTOR. Відредагований відновлений синтетичний запис підтверджено SQL-запитом у dev-базі. Основну та `medical_center_demo` не змінено. Скриншоти у файли не збережено: доступний браузерний інструмент надає зображення, але не надає описаного способу записати їх за вказаним шляхом.

`./mvnw clean verify`: **307 тестів виконано, 307 успішних, 0 failures, 0 errors, 0 skipped**, включно з 19 новими тестами модуля; PostgreSQL-тести — у `medical_center_entity_test`, Hibernate schema validation успішна. Перевірено CSRF, 401/403/404/409, історичні зв'язки та обробку порушення SQL UNIQUE. SHA-256 V1–V5 збігаються; `git diff --check` чистий. На першому прогоні нові контексти перевищили ліміт з'єднань PostgreSQL; розмір пулів нових тестів обмежено, наступні повні прогони успішні. Статус: **функціональний модуль реалізовано; файли скриншотів відсутні**. До завдання 08 не переходили.

## Завдання 08 — адміністративні довідники

2026-12-02. Реалізовано сервіси, DTO, REST і Vaadin-сторінки користувачів, спеціальностей, лікарів, медичних послуг та призначень лікар–послуга. ADMIN виконує зміни; RECEPTIONIST отримує лише дозволені каталоги; DOCTOR не отримує адміністративного доступу. Наявні сесії після зміни ролі або деактивації відхиляються. Паролі перевіряються на довжину та UTF-8-обмеження BCrypt, хеш не повертається в DTO.

Захист останнього ADMIN використовує транзакційне блокування рядка ролі; конкурентний тест підтвердив збереження одного активного адміністратора. Порядок блокувань і нові правила описано в [security-design.md](security-design.md) і [business-rules.md](business-rules.md). Неактивні зв'язки повторно активуються без дублювання; історична ціна й тривалість прийому не змінюються при редагуванні послуги.

`./mvnw clean verify`: **329 виконано, 329 успішно, 0 failures, 0 errors, 0 skipped**, включно з 22 новими перевірками; ізольована PostgreSQL `medical_center_entity_test`, Hibernate schema validation пройшла. SHA-256 V1–V5 збігаються; `git diff --check` чистий. На проміжному прогоні виявлено та виправлено розпакування null у фільтрі лікарів; фінальний прогін успішний.

Браузерна перевірка з наявною `medical_center_dev`: ADMIN створив спеціальність, послугу, профіль лікаря, призначення та змінив вартість; новий синтетичний лікар увійшов; RECEPTIONIST переглянув каталоги без кнопок редагування; прямий доступ лікаря та реєстратора до `/users` відхилено. Синтетичний обліковий запис для основного сценарію створено через REST API. Окремо користувач вручну ввів тестовий пароль і створив обліковий запис через браузерну форму; активну роль DOCTOR підтверджено в UI та PostgreSQL. Узгоджені збережені дані підтверджено SQL-запитом у dev-базі. Скриншоти не збережені. Основну й демонстраційну бази, міграції та технологічні версії не змінено. До завдання 09 не переходили.

## Завдання 09 — робочі графіки лікарів

Реалізовано `DoctorScheduleService` з DTO, REST `DoctorScheduleController` та Vaadin `/schedules`. ADMIN змінює графіки; RECEPTIONIST переглядає їх, DOCTOR бачить виключно власний. Сервіс використовує актуальну роль користувача, секунди без дробової частини, інтервали конкретних дат у `Europe/Kyiv`, консервативну відмову для неоднозначного, неіснуючого часу та переходу зміщення, перевірки перетинів і захист наявних прийомів. Рядок лікаря блокується до повторної перевірки; SQL EXCLUDE залишається остаточним захистом від перетинів. Протокол майбутнього бронювання — у [business-rules.md](business-rules.md).

`./mvnw clean verify` із `-Dspring.test.context.cache.maxSize=8`: **361 виконано, 361 успішний, 0 failures, 0 errors, 0 skipped**, з них 32 нові; ізольована PostgreSQL `medical_center_entity_test`, Hibernate schema validation пройшла. Окремі JVM UTC і Europe/Berlin: по 35 перевірок, усі успішні. Перевірено захищені статуси, CANCELLED/NO_SHOW, суміжні інтервали, конкурентний запис, CSRF, авторизацію та переходи часу. На першому повному прогоні перевищено ліміт клієнтів PostgreSQL через кеш тестових контекстів; після обмеження розміру кешу повний прогін успішний. SHA-256 V1–V5 збігаються; `git diff --check` чистий.

У браузері на вже наявній `medical_center_dev` перевірено ADMIN, створення двох інтервалів з перервою, конфлікт, редагування, видалення вільного інтервалу, перегляд RECEPTIONIST і власного графіка DOCTOR, заборону недозволеного доступу й перенаправлення анонімного користувача. Після виправлення повідомлення конфлікту повторно перевірено всередині форми. SQL-запит підтвердив синтетичний інтервал 2026-12-02 09:00–11:30 та відсутність видаленого; інші бази не змінювалися. Скриншоти не збережено. Бронювання прийомів не реалізовано; для безпечної конкурентності майбутній сервіс має дотримуватися задокументованого протоколу блокування. До завдання 10 не переходили.

## Завдання 10 — управління прийомами

Реалізовано `AppointmentService`, DTO, `AppointmentController` і Vaadin `/appointments`. Час подається як місцевий `LocalDateTime` Europe/Kyiv і зберігається як `Instant`; служба перевіряє мікросекундну точність, неіснуючі й неоднозначні години, належність одному графіку, активність і конфлікти. Ціна, тривалість і автор визначаються сервером; перенесення зберігає початкову ціну, тривалість, автора та зв'язки. Пропозиції з кроком 15 хвилин не резервують час. Дозволені переходи, межі та порядок блокувань наведено в [business-rules.md](business-rules.md).

Фактична команда повного запуску з JDK 27 та змінними `DB_URL`, `DB_USER`, `DB_PASSWORD` для `medical_center_entity_test`:

```sh
./mvnw -B -ntp -Dmaven.repo.local="$PWD/.mvn/local-repository" -Dspring.test.context.cache.maxSize=8 clean verify
```

Результат: **402 виконано, 402 успішно, 0 failures, 0 errors, 0 skipped**, у тому числі 41 новий тест. PostgreSQL ізольована, Hibernate schema validation пройшла. UTC та Europe/Berlin в окремих JVM — по 51 успішній часовій перевірці. Дев'ять окремих тестів конкурентності й відкату перевірили конфлікти лікаря/пацієнта, зміну графіка, архівування, деактивацію лікаря, послуги та призначення, конкуренцію переходів статусу і SQLSTATE 23P01 з повним відкатом транзакції. Залишається стороннє попередження Mockito про self-attach; версії залежностей не змінювалися.

Браузерна перевірка використала наявну `medical_center_dev`: RECEPTIONIST вибрав пацієнта, лікаря й послугу, переглянув пропозиції, створив і переніс прийом, позначив прибуття та скасував інший синтетичний запис. DOCTOR переглянув власний список і розпочав консультацію. У двох вкладках повторне бронювання попередньо запропонованого, але вже зайнятого часу відхилено з повідомленням про конфлікт. Сервісні та REST-тести підтвердили заборону доступу до чужого прийому; браузерний інструмент показав помилку навігації на відхилену HTTP-відповідь без відображення її коду. У PostgreSQL підтверджено три створені синтетичні записи зі статусами IN_PROGRESS, CANCELLED і SCHEDULED та відсутність дубліката відхиленого запису.

Під час браузерної перевірки помилково скасовано попередній синтетичний прийом № 7 у dev-базі. Його стан негайно відновлено до SCHEDULED, причину очищено, `updated_at` відновлено до `created_at` згідно з початковим demo-скриптом; результат перевірено SQL. Основну й демонстраційну БД не змінювали. Скриншоти не збережено. SHA-256 V1–V5 збігаються; `git diff --check` чистий. Медичні записи й завершення консультації не реалізовано. До завдання 11 не переходили.

## Завдання 11 — медичні записи та завершення консультації

Реалізовано транзакційне завершення власної консультації активним лікарем: створення одного медичного запису та перехід IN_PROGRESS → COMPLETED з повторною перевіркою прав і стану під блокуваннями. Запланований час, тривалість, ціна й автор бронювання зберігаються. Клінічні DTO перевіряють обов'язковий огляд та обмеження тексту; записи після завершення доступні лише для читання. Клінічний пошук із фільтрами й пагінацією обмежено записами поточного лікаря. Адміністративна історія повертає проєкцію без вибірки клінічних колонок. Межі, порядок блокувань і захист описано в [business-rules.md](business-rules.md) та [security-design.md](security-design.md).

REST: POST `/api/appointments/{id}/complete`; GET `/api/appointments/{id}/medical-record`, `/api/medical-records`, `/api/medical-records/{id}`, `/api/patients/{id}/visit-history`. Додано Vaadin-форму завершення, `/medical-records` та історію відвідувань на сторінці пацієнтів. Клінічні кінцеві точки доступні лише DOCTOR і обмежені власником; адміністративна історія — ADMIN/RECEPTIONIST. CSRF збережено.

Повна перевірка `./mvnw -B -ntp -Dmaven.repo.local="$PWD/.mvn/local-repository" -Dspring.test.context.cache.maxSize=8 clean verify` виконана на ізольованій PostgreSQL `medical_center_entity_test` з JDK 27; Hibernate schema validation пройшла. Незалежні транзакції перевірили конкурентне завершення: один успіх, один запис і статус COMPLETED. Дві окремі перевірки з імітованими збоями збереження запису та прийому підтвердили повний rollback обох таблиць; це не заявляється як тест усіх можливих апаратних або SQL-збоїв. SQL-перехоплювач підтвердив відсутність клінічних колонок у вибірці адміністративної історії. SHA-256 V1–V5 збігаються.

У браузері на `medical_center_dev` реєстратор створив новий синтетичний прийом № 504 і позначив прибуття; лікар розпочав консультацію, перевірив обов'язковість огляду, завершив її та переглянув створений запис. Він з'явився у списку лікаря, а PostgreSQL підтвердила COMPLETED і рівно один запис, час 13:00–13:30 UTC та 700.00. Історія реєстратора показала «Завершено» і факт запису без клінічного тексту; перехід реєстратора до `/medical-records` відхилено. Повторне завершення відхиляється сервісом і REST, що перевірено автоматично. Попередні демонстраційні прийоми цим сценарієм не змінювалися; основну та `medical_center_demo` не змінено.

Залишкові межі: прямі SQL/JDBC-операції можуть обійти сервісні перевірки й міжтабличний протокол, фізична схема не надає загальної гарантії COMPLETED ↔ запис; окремого журналу аудиту клінічних переглядів немає. Попередження Mockito self-attach і Spring Data про стабільність JSON-представлення Page залишаються; версії залежностей не змінено. Скриншоти не збережено. Коміт і push не виконувалися; до завдання 14 не переходили.

Підсумковий `clean verify` після останньої перевірки підміни ID: **433 тести виконано, 433 успішні, 0 failures, 0 errors, 0 skipped**, з них 31 новий. `git diff --check` без помилок. Статус завдання: **виконано** в описаних межах.

## Завдання 14 — статистика та інформаційно-пошукові запити

Додано `StatisticsService`, `StatisticsController`, DTO-проєкції, адміністративну сторінку `/statistics`, показники в кабінеті адміністратора та REST `/api/statistics/{summary,appointment-statuses,doctors,services,completed-value,monthly,patients-without-completed-visits}`. Агрегації виконуються в PostgreSQL, діапазон обмежено 366 днями з межами Europe/Kyiv і напіввідкритим часовим інтервалом. Q07 рахує лише COMPLETED; вартість — історична `price_at_booking`, це не оплата. Q09 охоплює всю історію. Окремий виклад SQL, приклади, розбіжності та оцінений EXPLAIN: [information-retrieval-queries.md](../database/information-retrieval-queries.md).

Контрольний SQL на `medical_center_dev` за 2026-11-03…2026-12-02 дав 400 прийомів, 350 завершених, 20 скасованих, 30 неявок і 225950.00 грн зафіксованої вартості, що збіглося з браузером. Інтерфейс показав картки, таблиці, розподіл, порожній стан і зміну періоду; доступ RECEPTIONIST та DOCTOR до `/statistics` відхилено. Під час перевірки наявні записи dev-бази не змінювалися. Q01–Q10 виконано на синтетичних даних; Q08 за всю історію — 226650.00 грн. Ізольовані PostgreSQL-тести в окремих JVM UTC та Europe/Berlin: по 12 успішних, без помилок і пропусків.

Система не веде облік платежів; нульові або відсутні значення статистики не є оцінкою оплати. Прямі SQL-представлення не виконують авторизацію; доступ контролюється HTTP, Vaadin і сервісом. V1–V5 не змінено, їхні SHA-256 збігаються; основну та демонстраційну бази не змінено. Скриншоти не збережено. Коміт і push не виконувалися; до завдання 15 не переходили.

Підсумковий `clean verify` з JDK 27, `-Dspring.test.context.cache.maxSize=8` та ізольованою `medical_center_entity_test`: **451 тест виконано, 451 успішний, 0 failures, 0 errors, 0 skipped**; 18 нових. Hibernate schema validation пройшла. Після перезапуску підтверджено показники та посилання на головній ADMIN. `git diff --check` без помилок. Статус: **виконано**.

## Завдання 15 — фінальна перевірка та локальне розгортання

Додано Maven-профіль production з Vaadin `build-frontend`, багатоступеневий Dockerfile Java 27 JDK → JRE, профіль Compose `container` із сервісами app/db, прив'язку портів до localhost та параметри ізоляції. Збережено попередній локальний запуск db, наявні міграції і фізичну схему. Підготовлено [інструкцію розгортання](deployment-guide.md), [фінальну перевірку](final-verification.md), [матеріали курсової](coursework-evidence.md), [перелік скриншотів](../screenshots/README.md) і оновлено README.

`clean verify` на окремій тестовій PostgreSQL: **451 успішний, 0 failures, 0 errors, 0 skipped**; Hibernate validate пройшла. Production JAR зібрано та запущено через `java -jar` у production-режимі; frontend і V1–V5 наявні, H2/devtools відсутні. ARM64 Docker build успішний. У новому Compose-проєкті пройдено наскрізний браузерний сценарій із синтетичним пацієнтом і прийомом 501; PostgreSQL підтвердила COMPLETED та один запис до і після перезапуску контейнерів. Перевірено ролі, CSRF, session fixation, logout, права клінічного доступу й деактивацію/зміну ролі. Q01–Q10 виконано на ізольованих синтетичних даних. V1–V5 за SHA-256 незмінні; `git diff --check` чистий.

Залишки: частина карток рольових кабінетів має застарілий напис «Заплановано»; навігація працює. Знімки не збережено, надано маршрут для кожного. Навчальний Compose не замінює HTTPS, належне керування секретами, резервне копіювання, аудит і обмежені права БД. Статус для локальної демонстрації: **READY WITH MINOR ISSUES**. Коміт/push не виконано.

Для підготовки Git збережено [перелік кандидатів](commit-files.txt): оригінальний `scripts/sql/demo_data.sql` виключено через відкритий синтетичний пароль у незмінному оригіналі; у виправленій копії видалено коментар із паролем і документовано зміну хешів після навчального імпорту. Повна перевірка історичного файлу контрольних сум у свіжому клоні потребує окремого надання збереженого оригіналу. Фактичні секрети й запропонований список перед комітом потребують остаточного ручного перегляду.

## Завдання 15.1 — остаточна підготовка до публікації

Усунуто застарілі позначки в рольових кабінетах; картки ADMIN, RECEPTIONIST і DOCTOR ведуть до сторінок, дозволених їхнім ролям. Виправлений demo SQL більше не містить фіксованого пароля або хешу; `scripts/init-training.py` отримує пароль у оператора та передає BCrypt-хеш через stdin. Оригінальний історичний demo SQL не змінено, він ігнорується Git. Незмінний історичний файл контрольних сум збережено; додано `published-sql-checksums.sha256` для самодостатнього свіжого клону.

У окремих базах перевірено ініціалізацію першого адміністратора (п'ять міграцій, BCrypt, вхід, створення іншого користувача, відсутність відкритих паролів у журналах) і demo-даних (15 користувачів, 100 пацієнтів, 500 прийомів, вхід із заданим паролем, заборона повторного наповнення). З кандидатів для коміту відтворено чисту копію без неопублікованого SQL та `.env`, з неї зібрано Docker-образ і запущено app/db на новій БД; міграції, ініціалізацію, вхід та створення користувача повторно підтверджено.

`clean verify`: **451 успішний, 0 failures, 0 errors, 0 skipped**; production JAR та Docker-образ перезібрано, рольові кабінети перевірено в браузері, SHA-256 V1–V5 збігаються, `git diff --check` чистий. Інструкція для 18 скриншотів збережена. Основну, демонстраційну та development-бази не змінено. Статус для навчальної демонстрації: **READY**. Коміт і push не виконано.

## Завдання 15.2.1. Таблиці, форми та українська локалізація

Додано спільні компоненти Vaadin для таблиць, меню дій, адаптивних форм, діалогів і українського відображення дат, часу, чисел та сум. `clean verify` успішний, усі 451 тести пройшли. Production JAR зібрано й запущено на порту 18091. SHA-256 міграцій V1–V5 збігаються. Геометрію дев'яти сторінок перевірено у Chromium на п'яти розмірах. Інтерактивні результати та відкриті пункти зафіксовано у [звіті UI/UX](ui-ux-verification.md).

## Завдання 15.3. Еталонні представлення Aura

Перебудовано вхід, оболонку, кабінет адміністратора, список і форму пацієнтів на Vaadin Aura. Production JAR на 18092. На тестовій PostgreSQL-базі пройшов `clean verify` із 451 успішним тестом. SHA-256 V1–V5 збігаються. Результати браузерної матриці й маршрут для ручного збереження восьми скриншотів є у [звіті UI/UX](ui-ux-verification.md).

### Доповнення 15.3. Функціональна перевірка

Прогін Chromium на 18094 підтвердив створення, редагування, архівування та відновлення синтетичного пацієнта. PostgreSQL підтвердив дані запису і 102 активні картки, які знайдено на шести сторінках без дублів. У [матриці](ui-functional-test-matrix.md) 57 сценаріїв, з них 31 PASS і 26 NOT TESTED. Повне приймання ще відкрите.

### Візуальне уточнення Aura за наданими знімками

Оновлено спільну навігацію, кабінет адміністратора та реєстр пацієнтів. Збірка для перегляду працює на 18095 із синтетичною PostgreSQL-базою в режимі читання. На п’яти контрольних розмірах Chromium ширина документа відповідала viewport. На 320 px перевірено відкриття деталей із меню рядка й доступність кнопок форми. Production package і Maven verify успішні, 451 тест пройшов. SHA-256 міграцій V1–V5 збігаються.

### Фото на вході, компактні дії та графіки статистики

Локальна production-збірка працює на 18095. Вхід використовує наданий JPEG та штатний LoginForm. У верхній панелі прибрано дубль назви. У таблицях меню відкривається іконкою з доступною назвою. У прийомах відсутнє порожнє меню для записів без дозволених дій. Статистика показує статуси, динаміку за місяцями та п’ять послуг за кількістю завершених прийомів. Пагінація звітів використовує останній застосований період та вимикає кнопки на межах.

У Chromium пройдено шість сторінок пацієнтів і прийомів та дві сторінки медичних записів. Для користувачів, лікарів, спеціальностей, послуг, історії відвідувань, призначених послуг лікаря і трьох таблиць звітів синтетична добірка дала одну сторінку, де перевірено крайні стани. На річному фільтрі графіки відобразили шість статусів, тринадцять календарних місяців, яких торкнувся період, і п’ять послуг. Запуск використовує синтетичну PostgreSQL-базу в режимі читання.

### Уточнення макета входу й таблиць

Темна форма входу займає ліву панель, медичне фото — праву. Назву Medical Center повернуто до перемикача навігації. Таблиці пацієнтів, лікарів, послуг і користувачів використовують спільний компонент позначки стану зі своїми предметними підписами.

Production clean verify пройшов на ізольованій PostgreSQL: 451 тест, усі успішні. Контрольні суми V1–V5 збіглися. Після перезапуску на порту 18095 сторінка входу та JPEG повернули HTTP 200, сервер видав оновлений CSS.

### Світла панель входу та перевірка станів

На сторінці входу над формою розміщено MEDICAL CENTER. Пагінація таблиць, статистики й вкладених списків використовує Ui.pagination із лівим вирівнюванням. Production clean verify на ізольованій PostgreSQL виконав 451 тест без помилок і пропусків.

Chrome на окремій доступній для запису навчальній копії перевірив фон панелі, вхід, створення користувача та вісім переходів стану в таблицях користувачів, лікарів, послуг і пацієнтів. Фактичні координати першої кнопки підтвердили ліве вирівнювання дев’яти панелей на семи сторінках. Також відкрито графіки. Решту операцій покривають наявні тести в межах їхніх сценаріїв. Суцільний браузерний прохід усіх операцій усіх ролей цим запуском не підтверджено.
