# Контракт точності часових атрибутів — № 04.6.2б

Дата: 2026-12-02. PostgreSQL 17.12, Hibernate ORM 7.4.15.Final, JDK 27.0.1.1.

## Правила

- `DoctorSchedule.startTime` та `endTime`: `LocalTime.getNano() == 0`, тобто
  значення з точністю до секунди. `@SecondPrecision` застосовано до обох полів.
- `Appointment.startAt` та `endAt`: `Instant.getNano() % 1000 == 0`, тобто
  точність до мікросекунди. `@MicrosecondPrecision` застосовано до обох полів.
- Обидва валідатори приймають `null`; обов’язковість цих чотирьох полів визначено
  окремими `@NotNull`. `createdAt`/`updatedAt` цими правилами не змінювалися.

Значення з надлишковою точністю відхиляються, а не округлюються чи відсікаються:
це запобігає непомітній зміні межі графіка або моменту прийому. Для майбутніх DTO
повторно використовувати ті самі анотації та перевіряти `@NotNull` окремо.

## Межі захисту

Jakarta Bean Validation виконується при звичайному збереженні й оновленні сутності
Hibernate; перевірено `ConstraintViolationException` та propertyPath під час
`persist`/`flush`. Округлення PostgreSQL і JDBC поза ORM досліджено в окремих CAST.
Прямі SQL/JDBC, bulk JPQL/SQL UPDATE та інші способи, які обходять entity lifecycle,
не захищаються цими анотаціями. Фізичні `TIME(0)` і `TIMESTAMPTZ` не змінено.
`@JdbcTypeCode(SqlTypes.LOCAL_TIME)` і налаштування timezone UTC залишаються.
Історичні вимірювання збережені в [temporal-precision-report.md](temporal-precision-report.md).

## Перевірки

`./mvnw clean verify` на ізольованій PostgreSQL-базі `medical_center_entity_test`:
**114 тестів, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**, Hibernate
`ddl-auto=validate` успішна.

- `SecondPrecisionValidatorTest`: 10 тестів — граничні значення, null, Jakarta Validator.
- `MicrosecondPrecisionValidatorTest`: 10 тестів — граничні значення, null, Jakarta Validator.
- `TemporalPrecisionValidationPostgresTest`: 9 ізольованих транзакцій — INSERT,
  відхилення обох полів і межі доби, UPDATE обох типів, незмінність збереженого
  значення після помилки, round-trip допустимих значень через JDBC та EntityManager.
- `TemporalPrecisionPostgresTest`: 12 дослідницьких випадків, оновлено перевірки
  відхилення Hibernate; прямі JDBC/SQL CAST продовжують фіксувати округлення.
- `DoctorScheduleTimezonePostgresTest`: 12 тестів — регресії local-time mapping.

Загальна кількість включає всі попередні тести; для відповідних викликів Bean
Validation протестовано тип винятку та шлях атрибута. Тести точності UPDATE
перевіряють попереднє значення через JDBC після відхиленого flush у тій самій
транзакції; транзакція після тесту відкочується. Безпека окремого репозиторію та
передчасні сервісні бізнес-правила не входять у межі цього етапу.

Міграції V1–V5: SHA-256 OK; `git diff --check` без помилок. Основну і demo БД не
змінено. Попередження Mockito/JDK про dynamic agent залишається.

## Системні часові мітки — завдання № 04.6.2в

`User` та `Patient` при створенні, `Appointment` та `MedicalRecord` при створенні
й оновленні використовують `TemporalAuditSupport`. Нормалізація відсікає наносекунди
до мікросекунд (`truncatedTo(MICROS)`); для Appointment/MedicalRecord початкові
createdAt та updatedAt отримують одне й те саме значення. На звичайному ORM UPDATE:
`updatedAt = max(normalizedNow, previousUpdatedAt, createdAt)`. Попередні timestamps
із PostgreSQL уже мають мікросекундну точність; штучна мікросекунда не додається.
createdAt не має публічного setter та позначений `updatable=false`; updatedAt також
не має публічного setter. Цей алгоритм не застосовується до startAt/endAt графіків
і прийомів: їхній контракт відхилення надлишкової точності збережено.

Гарантія діє для звичайних ORM-операцій над актуальним станом сутності. Прямі SQL,
JDBC UPDATE, JPQL bulk UPDATE та конкурентні оновлення із застарілим станом
обходять або можуть порушити гарантію. @Version, нових стовпців чи тригерів немає;
для конкурентності потрібні узгоджені сервісні транзакції та блокування.

На PostgreSQL 17.12 в ізольованій базі `medical_center_entity_test` перевірено
створення всіх чотирьох сутностей, SQL/JDBC і clear/find, незмінність createdAt,
послідовні оновлення та сценарії із майбутнім попереднім updatedAt, заданим SQL
для Appointment і MedicalRecord. Модульні тести з фіксованими Instant перевіряють
відсікання, межу секунди, однаковий час і відкат годинника без Thread.sleep.
`./mvnw clean verify`: BUILD SUCCESS, 128 тестів, 0 failures, 0 errors, 0 skipped;
Hibernate schema validation успішна. Валідація бізнес-часу і JDBC LocalTime mapping
завдання 04.6.2а/б залишилися незмінними.
