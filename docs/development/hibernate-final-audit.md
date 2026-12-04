# Повторний технічний аудит Hibernate — № 04.8

Дата: 2026-12-02. **Остаточний статус: READY WITH MINOR ISSUES.** Підтверджених
блокувальних проблем для наступного етапу створення репозиторіїв не виявлено.
Первинний [hibernate-audit.md](hibernate-audit.md) збережено як історичний документ.

## 1. Мета і джерела

Повторно перевірено попередні висновки за актуальними Java-класами, валідаторами,
тестами, V1–V5, незалежним `entity-mapping-contract.txt` і звітами 04.6–04.7.
Перевірено runtime на ізольованій PostgreSQL, а не лише попередні звіти. Десять
сутностей містять 72 предметні стовпці; структура БД є джерелом Flyway.

## 2. Матриця проблем первинного аудиту

| Проблема | Статус | Доказ і межі |
|---|---|---|
| H1: неточність часу та зсув LocalTime | **RESOLVED** у погодженому ORM-контракті | `DoctorSchedule.java:30`/`:36`: `@JdbcTypeCode(LOCAL_TIME)` + `@SecondPrecision`; `Appointment.java:32`/`:37`: `@MicrosecondPrecision`. `DoctorScheduleTimezonePostgresTest` перевіряє фізичну БД і Hibernate в окремих JVM, `TemporalPrecisionValidationPostgresTest` — відхилення при INSERT/UPDATE і незмінність збереженого значення; unit tests валідаторів перевіряють межі. Прямі SQL/JDBC та bulk операції цей контракт не забезпечує. Історичні вимірювання збережено в `temporal-precision-report.md`. |
| M1: перевірка лише назв стовпців | **PARTIALLY RESOLVED** | Незалежний текстовий контракт із 72 записів, `EntityMappingContractPostgresTest.java:physicalColumnsMatchIndependentContract`, `javaAttributesAndHibernateColumnsMatchContract`, тест навмисних помилок. Фізичні типи, nullability, довжини, ключі та precision автоматично звіряються із каталогом; усі ефективні Hibernate nullability/length/precision і JDBC descriptors для кожного поля автоматично не порівнюються. Межу та ручну звірку описано у `docs/database/entity-mapping-verification.md`. |
| M2: updatedAt може зменшитися при зсуві годинника | **RESOLVED** для послідовного ORM-оновлення актуальної сутності | `TemporalAuditSupport.java:15`: max нормалізованого now, previousUpdatedAt, createdAt; `Appointment.java:77` і `MedicalRecord.java:56` використовують callback. `TemporalAuditSupportTest` та `AuditTimestampsPostgresTest` перевіряють відкат часу і майбутнє попереднє значення з PostgreSQL. Не є гарантією для bulk/JDBC або конкурентного застарілого стану. |
| L1: не всі UNIQUE продубльовані в JPA-анотаціях | **NOT RESOLVED — неблокувальний борг** | SQL-обмеження V2 залишилися єдиним джерелом фізичної схеми; `EntityMappingContractPostgresTest` перевіряє UNIQUE у pg_constraint. Неповні JPA-анотації можуть не відображати UNIQUE для інструментів, що читають лише ORM metadata; для використання чинної БД це не послаблює PostgreSQL. Окремого рішення про додавання дубльованих анотацій не приймалося. |
| I1: production executable JAR / Vaadin frontend | **NOT RESOLVED — поза ORM-аудитом** | Раніше JAR без підготовленого frontend bundle не стартував; повторний аудит запускав тести, а не production JAR. Потрібна окрема перевірка виробничої збірки та запуску; це не блокує реалізацію репозиторіїв. |

## 3. Модель і архітектурна готовність

- Дев’ять простих сутностей мають `Long`/IDENTITY; для майбутнього
  `JpaRepository<DoctorService, DoctorServiceId>` ключ Serializable, value-based
  equals/hashCode за обома Long-полями, @EmbeddedId та два @MapsId. Батьківські
  сутності при створенні DoctorService вже повинні мати ID.
- `Appointment.doctorService` має два @JoinColumn, що відповідають **одному**
  складеному FK на `(doctor_id,service_id)`. `MedicalRecord.appointment` і
  `Doctor.user` — @OneToOne з UNIQUE. Каталожні тести перевіряють усі 10 FK,
  PK, цілі та порядок колонок; Hibernate writer-property тест і schema validation
  не виявили дубльованих записуваних mapping у перевіреній моделі. Окремі межі
  тесту derived ID і ефективних Hibernate властивостей — у матриці 04.7.
- Усі зв’язки однобічні, позначені LAZY/optional=false, без REMOVE/ALL. Модель
  придатна для JPQL і derived paths через назви Java-атрибутів, зокрема
  `doctorService.doctor`/`medicalService` та `id.doctorId`; конкретні майбутні
  derived query names тут не створювалися й не запускалися. `open-in-view=false`:
  сервісам потрібні транзакції та цілеспрямоване завантаження/DTO, інакше можливі
  LazyInitializationException або N+1; це ризик реалізації, не підтверджена помилка.
- Перевірено незалежний контракт 72 рядків (не створюється з анотацій під час
  тесту), каталожне порівняння та JPA/Hibernate metadata; 10 Entity, 72 фізичні
  стовпці. Hibernate schema validation доповнюється перевірками SQL-обмежень і
  не доводить їх повноту сама. Enum, NUMERIC, TEXT і часові типи мають окремі
  тести. Повне автоматичне порівняння всіх effective ORM metadata залишається M1.
- Погоджені бізнес-правила можна розмістити у сервісному шарі без нової схеми,
  використовуючи наявні стовпці, транзакції та блокування. Це архітектурний
  висновок, а не доказ реалізації чи конкурентного тестування майбутніх сервісів.

## 4. Фактичні регресійні перевірки

`./mvnw clean verify` із JDK 27.0.1.1, Maven 3.9.11 і DB_URL, явно спрямованим на
`jdbc:postgresql://localhost:5432/medical_center_entity_test`: **BUILD SUCCESS**;
PostgreSQL 17.12, Hibernate `ddl-auto=validate`, Flyway перевірив V1–V5.
Surefire: 15 XML-звітів, **136 виконано, 136 успішно, 0 failures, 0 errors,
0 skipped**. Failsafe plugin/звіти не налаштовані; інтеграційні тести виконано
Surefire, PostgreSQL JDBC/URL підтверджено логом. Тести використовують rollback;
PostgreSQL identity sequences у тестовій БД можуть просуватися.

Окремі послідовні JVM, перевірений `ZoneId.systemDefault()` і прямі JDBC-читання:

| JVM | Фактичний ZoneId | Результат |
|---|---|---|
| UTC | UTC | 37/37, 0 failed, 0 skipped |
| Europe/Berlin | Europe/Berlin | 37/37, 0 failed, 0 skipped |
| Europe/Kyiv | Europe/Kyiv | 37/37, 0 failed, 0 skipped |
| America/New_York | America/New_York | 37/37, 0 failed, 0 skipped |

Це чотири повторні набори, а не додаткові унікальні тести загального clean verify.
Перевірено 00:00:00, 08:00:00, 09:00:00, 12:30:45, 18:00:00 та 23:59:59,
JDBC↔Hibernate, зміну та дати графіка, суміжність/конфлікти, регресії LocalDate
і Instant. `shasum -a 256 -c docs/database/sql-checksums.sha256` — V1–V5 OK;
`git diff --check` без помилок. `git status --short`: поточні файли є untracked
або intent-to-add з попередніх етапів; звичайний diff не включає untracked,
тому вони читалися окремо. Commit/push не виконано.

## 5. Невирішені проблеми та борг

M1 частково закрито: автоматизація не охоплює кожну effective ORM властивість;
L1 та I1 залишаються як наведено в матриці. Наявний Mockito/Byte Buddy warning
щодо динамічного завантаження агента — сторонній неблокувальний технічний борг;
версії та конфігурацію не змінено. Production JAR — окреме завдання.
Формального окремого схвалення цих пунктів як боргу не зафіксовано; вони явно
розкриті тут і не є підтвердженими блокерами етапу репозиторіїв.

## 6. Межі поточних гарантій

Bean Validation не захищає прямі SQL/JDBC і bulk JPQL. Lifecycle callbacks не
забезпечують неспадання updatedAt для concurrent stale-state updates або bulk/
прямих SQL-записів; @Version/тригерів немає. Міжтабличні правила (ролі, активність,
графік, статуси, авторство та атомарне завершення) належать до сервісів. Для
конкурентного бронювання й зміни графіків потрібні транзакції та узгоджений
порядок блокувань, а EXCLUDE залишається останнім бар’єром конфліктів. Авторизація
та захист медичних даних будуть реалізовані на наступних етапах; VIEW не є межею
доступу. Ці межі та конкретні бізнес-правила зафіксовані у
`temporal-precision-contract.md` і `business-rules.md`; відсутність сервісів зараз
не класифікується як дефект предметної моделі.

## 7. Рекомендації та висновок

Для наступних репозиторіїв використовувати Long для простих ID і DoctorServiceId
для складеного; тестувати derived paths і JPQL на PostgreSQL. У сервісах визначити
явні транзакційні межі, fetch plans і блокування, повторно використовувати precision
constraints у DTO, реалізувати авторизацію та інваріанти. Окремо покращити автоматичне
порівняння effective Hibernate metadata і перевірити production bundle.

**READY WITH MINOR ISSUES**: підтверджені проблеми часу в межах погодженого ORM
контракту усунено; залишки є неблокувальними, а їхні межі розкрито. Цей висновок
не створює репозиторіїв і не підміняє майбутніх перевірок сервісного шару.
