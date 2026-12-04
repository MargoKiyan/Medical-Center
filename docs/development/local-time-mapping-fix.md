# Виправлення LocalTime mapping — № 04.6.2а

Дата: 2026-12-02. Статус: **виконано для часу з точністю до секунди**.

## Версії та джерела

Hibernate ORM 7.4.15.Final, pgJDBC 42.7.14, PostgreSQL 17.12,
OpenJDK 27.0.1.1, Maven 3.9.11. Документація лінії [Hibernate 7.4](https://docs.hibernate.org/orm/7.4/userguide/html_single/) (опублікована сторінка 7.4.17.Final) описує окремий JdbcTypeCode як альтернативу глобальному direct JDBC; [pgJDBC Java Time](https://jdbc.postgresql.org/documentation/query/#using-java-8-date-and-time-classes) описує LocalTime для TIME WITHOUT TIME ZONE. Фактичні версії додатково перевірено тестами.

## Причина і зміна

Старий mapping використовував шлях TIME з JDBC timezone UTC та локальним часовим
поясом JVM. Експеримент 04.6.1 за JVM Europe/Berlin показав Java 09:00 → PostgreSQL
08:00 → Hibernate 09:00; конкретний внутрішній рядок драйвера не інструментувався.
У DoctorSchedule на обох полях додано `@JdbcTypeCode(SqlTypes.LOCAL_TIME)`;
це використовує JDBC 4.2 передачу/отримання LocalTime без timezone-конверсії.
Фізичний тип залишається TIME(0) WITHOUT TIME ZONE, Hibernate JDBC timezone — UTC;
глобальний java_time_use_direct_jdbc не увімкнено, JVM timezone не примушується до UTC.

## Окремі JVM і регресії

Запуски послідовно у чотирьох окремих Surefire JVM через
`-DargLine=-Duser.timezone=<zone> -Dtest.expectedZone=<zone>`; тест перевіряв
фактичний ZoneId.systemDefault(). У кожній зоні окремо виконано 37 тестів
(12 графіків, 24 Appointment та 1 базовий Entity):

| JVM | Фактичний ZoneId | Результат |
|---|---|---|
| UTC | UTC | 37/37 успішно |
| Europe/Berlin | Europe/Berlin | 37/37 успішно |
| Europe/Kyiv | Europe/Kyiv | 37/37 успішно |
| America/New_York | America/New_York | 37/37 успішно |

У кожній JVM через Hibernate persist/flush, прямий JDBC getObject(LocalTime),
clear/find перевірено однакові результати (date 2026-12-10 збережено):

| Вхід Java | PostgreSQL, досліджувана межа | Hibernate після читання |
|---|---|---|
| 00:00:00 | 00:00:00 | 00:00:00 |
| 08:00:00 | 08:00:00 | 08:00:00 |
| 09:00:00 | 09:00:00 | 09:00:00 |
| 12:30:45 | 12:30:45 | 12:30:45 |
| 18:00:00 | 18:00:00 | 18:00:00 |
| 23:59:59 | 23:59:59 | 23:59:59 |

Для 23:59:59 це endTime із startTime 23:59:58; для решти — startTime та
endTime на секунду пізніше. Перевірено обидві межі, збереження workDate,
Hibernate→JDBC, JDBC→Hibernate, update, суміжні й конфліктні інтервали та графіки
на різних датах. AppointmentPostgresTest і EntityPostgresTest додатково перевіряють
Instant і LocalDate в кожній JVM. Hibernate schema validation пройшла.

Повний `./mvnw verify`: BUILD SUCCESS, 85 тестів, 85 успішних, 0 failures,
0 errors, 0 skipped. Включено раніше наявні дослідження. Старий TemporalPrecisionPostgresTest
перетворено з assertions старого зсуву на перевірку фактичного значення без зсуву;
історичний temporal-precision-report.md збережено без змін. Дробові значення продовжують
тестуватися як фактичне округлення, а при 23:59:59.999999999 тепер JPA отримує
23514 CHECK (драйвер/БД округлюють до забороненого 24:00). Заборону дробових секунд
і окрему політику надлишкової точності Instant не реалізовано.

## Наявні дані

Тільки read-only агрегати: основна medical_center: 0 графіків; medical_center_demo:
240, дати 2026-11-22…2026-12-12, мінімальний початок 09:00, максимальний кінець 17:00.
Задокументоване попереднє створення demo — scripts/sql/demo_data_corrected.sql,
прямий SQL; засів основної відсутній. Схема doctor_schedules не містить стовпців
походження, автора чи часу створення, тому самі рядки не дозволяють достовірно
виключити додаткові записи/оновлення попереднім Hibernate mapping. Конкретні
помилкові рядки за наявними свідченнями не доведені; якщо графіки могли редагуватися
через старе відображення поза задокументованим тестуванням, потрібна окрема звірка
із джерелом істини. Масового UPDATE і змін у цих базах не виконувалося.

## Файли та перевірки

Змінено `DoctorSchedule.java`, `TemporalPrecisionPostgresTest.java`,
`implementation-report.md`; створено `DoctorScheduleTimezonePostgresTest.java` та
цей звіт. `temporal-precision-report.md` збережено історично незміненим.
V1–V5 SHA-256 — OK; `git diff --check` — без помилок; commit/push не виконано.
Mockito/JDK попередження про динамічний агент залишається поза межами завдання.
