# Технічний аудит Hibernate — завдання № 04.5

Дата: 2026-12-02. **Статус: NOT READY**. Рекомендовано усунути HIGH-проблему точності перед переходом до репозиторіїв. Змін Java/SQL або структури БД в аудиті не виконано.

## 1. Модель і методика

Десять @Entity відображають десять предметних таблиць PostgreSQL, 72 стовпці; асоціації однобічні. Міграції V1–V5 та всі Java-файли/тести переглянуто безпосередньо. Hibernate 7.4.15.Final, Jakarta Persistence 3.2.0; [Hibernate ORM 7.4 User Guide](https://docs.hibernate.org/orm/7.4/userguide/html_single/) доступний як 7.4.17.Final, [Jakarta Persistence 3.2](https://jakarta.ee/specifications/persistence/3.2/jakarta-persistence-spec-3.2). Патч-версія довідника Hibernate відрізняється; результати runtime перевірені на фактичній 7.4.15.Final.

## 2. Матриця 72 стовпців

Кожен елемент — `стовпець: SQL-тип: nullability`. Стовпці асоціацій і складений ID включено; перелік звірено з V1 та полями/анотаціями Java і каталожним тестом. SQL PK для `id` і складеного PK означає NOT NULL навіть без явного NOT NULL у V1.

| Таблиця → сутність | Стовпці |
|---|---|
| roles → Role | `id` BIGINT NOT NULL, `name` VARCHAR(30) NOT NULL, `description` VARCHAR(255) NULL |
| users → User | `id` BIGINT NOT NULL, `username` VARCHAR(50) NOT NULL, `password_hash` VARCHAR(255) NOT NULL, `role_id` BIGINT NOT NULL, `is_active` BOOLEAN NOT NULL, `created_at` TIMESTAMPTZ NOT NULL |
| patients → Patient | `id` BIGINT NOT NULL, `card_number` VARCHAR(24) NOT NULL, `last_name` VARCHAR(100) NOT NULL, `first_name` VARCHAR(100) NOT NULL, `middle_name` VARCHAR(100) NULL, `birth_date` DATE NOT NULL, `gender` VARCHAR(20) NULL, `phone` VARCHAR(20) NOT NULL, `email` VARCHAR(254) NULL, `address` VARCHAR(255) NULL, `created_at` TIMESTAMPTZ NOT NULL, `is_active` BOOLEAN NOT NULL |
| specialties → Specialty | `id` BIGINT NOT NULL, `name` VARCHAR(100) NOT NULL, `description` TEXT NULL |
| doctors → Doctor | `id` BIGINT NOT NULL, `user_id` BIGINT NOT NULL, `specialty_id` BIGINT NOT NULL, `last_name` VARCHAR(100) NOT NULL, `first_name` VARCHAR(100) NOT NULL, `middle_name` VARCHAR(100) NULL, `phone` VARCHAR(20) NULL, `email` VARCHAR(254) NULL, `hire_date` DATE NOT NULL, `qualification` TEXT NULL, `is_active` BOOLEAN NOT NULL |
| medical_services → MedicalService | `id` BIGINT NOT NULL, `name` VARCHAR(150) NOT NULL, `description` TEXT NULL, `price` NUMERIC(10,2) NOT NULL, `duration_minutes` INTEGER NOT NULL, `is_active` BOOLEAN NOT NULL |
| doctor_services → DoctorService | `doctor_id` BIGINT NOT NULL, `service_id` BIGINT NOT NULL, `is_active` BOOLEAN NOT NULL |
| doctor_schedules → DoctorSchedule | `id` BIGINT NOT NULL, `doctor_id` BIGINT NOT NULL, `work_date` DATE NOT NULL, `start_time` TIME(0) NOT NULL, `end_time` TIME(0) NOT NULL |
| appointments → Appointment | `id` BIGINT NOT NULL, `patient_id` BIGINT NOT NULL, `doctor_id` BIGINT NOT NULL, `service_id` BIGINT NOT NULL, `created_by` BIGINT NOT NULL, `start_at` TIMESTAMPTZ NOT NULL, `end_at` TIMESTAMPTZ NOT NULL, `price_at_booking` NUMERIC(10,2) NOT NULL, `status` VARCHAR(20) NOT NULL, `notes` TEXT NULL, `cancellation_reason` TEXT NULL, `created_at` TIMESTAMPTZ NOT NULL, `updated_at` TIMESTAMPTZ NOT NULL |
| medical_records → MedicalRecord | `id` BIGINT NOT NULL, `appointment_id` BIGINT NOT NULL, `complaints` TEXT NULL, `anamnesis` TEXT NULL, `examination_results` TEXT NOT NULL, `diagnosis` TEXT NULL, `recommendations` TEXT NULL, `notes` TEXT NULL, `created_at` TIMESTAMPTZ NOT NULL, `updated_at` TIMESTAMPTZ NOT NULL |

ID усіх простих PK — Long/IDENTITY; doctor_services — складений ключ Long/Long. VARCHAR довжини та nullable властивості звірено з V1; role.name/gender/status — STRING/VARCHAR відповідно 30/20/20. NUMERIC — BigDecimal(10,2). TEXT — String columnDefinition=text, без @Lob; DATE — LocalDate, TIME(0) — LocalTime, TIMESTAMPTZ — Instant. `is_active=true`, SCHEDULED, createdAt/updatedAt встановлюються в Java; у БД наявні DEFAULT. Для PK nullable=false визначається ключем, а не явно в @Column. Деякі UNIQUE (roles.name, users.username, patients.card_number, specialties.name, medical_services.name) задані в V2, а не у @Column; БД забезпечує їх, але Java-метадані не описують ці UNIQUE. Doctor.user і MedicalRecord.appointment мають unique=true.

## 3. Ключі і зв’язки

9 простих IDENTITY, DoctorServiceId — @Embeddable/Serializable, equals/hashCode за двома полями без setter; два @MapsId. @JoinColumns Appointment відображає одну пару doctor_id/service_id на PK DoctorService; окремих дублюючих записуваних полів немає. Doctor→User і MedicalRecord→Appointment — owning @OneToOne з unique; усі ManyToOne/OneToOne оголошено LAZY/optional=false, без каскаду REMOVE/ALL і зворотних колекцій. Hibernate validate і PostgreSQL FK-тести пройшли; фактичне ліниве завантаження не вимірювали SQL-лічильником. Реалізація DoctorService вимагає присвоєні ID батьків і не надає setter ключа/зв’язків.

## 4. Якість коду та часові мітки

Назви класів/полів відповідають Java conventions; поля private, у всіх сутностей protected no-arg конструктор, getter/setter ID немає, toString не перевизначено. Стиль анотацій та імпортів не цілком єдиний, Bean Validation додано переважно для сутностей 04.2/04.3, а не всіх обов’язкових полів: БД залишається останнім захистом. Lifecycle callbacks обрізають createdAt/updatedAt до мікросекунд; createdAt updatable=false, @PreUpdate оновлює updatedAt, але може піти назад при відхиленні годинника (див. M2). Значення startAt/endAt і LocalTime не нормалізуються (H1). @PreUpdate виконується при ORM update, а не для bulk SQL/JPQL; це потенційне обмеження майбутніх сервісів. При open-in-view=false доступ до неініціалізованих LAZY зв’язків після завершення контексту може викликати LazyInitializationException; це майбутній ризик, а не фактична помилка в наявному UI/API. Планувати fetch у транзакціях і DTO. Не встановлено рекурсивних toString або автоматичного cascade видалення.

## 5. Безпека

Секрет DB_PASSWORD береться з середовища; `.env` ігнорується Git, `.env.example` без непорожнього DB_PASSWORD. У вихідних тестах є синтетичні placeholder-хеші; `demo_data.sql` містить явно опублікований навчальний пароль і bcrypt-хеш — використовувати тільки в окремій demo БД, не вважати справжнім секретом. У Java-сутностях не виявлено медичних даних у toString або логуванні; повну відсутність секретів у довільних бінарних файлах/історії без незалежного секрет-сканера не гарантуємо. Git-репозиторій наразі без комітів; файли є untracked/intent-to-add. Spring Security/CSRF глобально не вимкнені. H2 test scope і окремий профіль; PostgreSQL стандартний, перевірки вимагають точний DB_URL тестової БД. Spring за замовчуванням генерує тимчасовий пароль і виводить у test/runtime логах; у локальних ігнорованих Surefire/тимчасових логах він може бути присутній. Не зберігати/публікувати ці логи без очищення; повна автентифікація відкладена.

## 6. Тестування

Команда `JAVA_HOME=/tmp/medical-jdk27/jdk-27.0.1.1.jdk/Contents/Home MAVEN_USER_HOME=$PWD/.mvn/user-home ./mvnw -B -ntp -Dmaven.repo.local=$PWD/.mvn/local-repository clean verify` виконана з DB_URL/DB_USER/DB_PASSWORD у середовищі без виведення значень. OpenJDK 27.0.1.1, Maven 3.9.11, PostgreSQL 17.12 `medical_center_entity_test`, Hibernate `ddl-auto=validate`: BUILD SUCCESS. Surefire XML: Appointment 24, DoctorEntities 11, DoctorService 12, DoctorServiceId 3, базові Entity 1, MedicalRecord 9, coverage 1 = **61**, failures 0, errors 0, skipped 0. Failsafe не налаштований, його звітів немає: PostgreSQL-тести реально виконані Surefire, URL та PostgreSQL JDBC підтверджено логом. Flyway підтвердив V1–V5, схема актуальна. Тести використовують rollback та фікстури на транзакцію; негативні SQL виконуються через JDBC і SQLSTATE/constraint перевіряються. Послідовності ID PostgreSQL не відкочуються, але тестова БД ізольована. Тести не встановлюють порядок методів; явної залежності від порядку не знайдено, рандомізоване виконання не проводилось.

Покрито PK/FK/UNIQUE/CHECK/EXCLUDE, суміжні інтервали, статуси, історичну вартість після зміни каталогу, засів/читання, timestamp callback на звичайному update. Покриття не доводить: однакові типи/довжини/nullability всіх 72 колонок runtime-тестом, lazy SQL-count, часову точність довільних наносекунд, конкурентні сценарії, порядок updatedAt при зсуві годинника. Майбутні сервісні тести: активність лікаря/пацієнта/послуги, графік і його конкурентні зміни, статусні переходи, роль/авторство, транзакційне завершення з медзаписом, locking та авторизація. Це відкладена логіка, не дефект ORM.

Mockito inline mock maker використовує самопідключення Byte Buddy agent; JDK попереджає про майбутню заборону dynamic agent loading. Можливе штатне усунення — запуск Mockito як javaagent згідно з [документацією Mockito](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html#0.3) і перевірка конфігурації Surefire; у межах аудиту залежності/конфігурацію не змінено.

## 7. Проблеми та рекомендації

### H1 — HIGH: втрата точності часу без явного контракту

- Файли: `src/main/java/com/medicalcenter/entity/DoctorSchedule.java:27`, `:36`, `src/main/java/com/medicalcenter/entity/Appointment.java:57`, `:86`.
- Причина: LocalTime приймає наносекунди, а PostgreSQL `TIME(0)` зберігає секунди; Instant має наносекунди, TIMESTAMPTZ зберігає мікросекунди. Конструктори/setters не перевіряють і не нормалізують вхідні значення.
- Доказ у тестовій PostgreSQL: `time(0) '09:15:12.600'` → `09:15:13`, TIMESTAMPTZ `.123456789` → `.123457`. Наявні тести використовують секунди/мікросекунди, отже не перевіряють довільну точність; фактичну JDBC/JPA передачу субсекунд у цьому аудиті окремо не виміряно.
- Наслідок: час після запису може відрізнятися від вхідного, межі графіків і записів можуть змінюватися в процесі збереження; точна поведінка JDBC потребує регресійного тесту.
- Рекомендація: погодити контракт точності, на межі введення відхиляти або явно нормалізувати значення, враховуючи округлення PostgreSQL, і протестувати JPA round-trip/межі. Не змінювати схему довільно.

### M1 — MEDIUM: тест покриття стовпців не перевіряє всі властивості

- `src/test/java/com/medicalcenter/entity/EntityColumnCoveragePostgresTest.java:16`, `:24`–`:35`.
- Причина: збираються імена анотацій у Set; типи, довжини, nullability, writable-дублікати й UNIQUE не порівнюються; Set приховує дублікати.
- Доказ: код тесту порівнює множини назв і кількість 72; Hibernate validate успішний, але це не є гарантією усіх цих властивостей.
- Наслідок: регресія властивості може пройти як покриття 72 колонок.
- Виправлення: окремо порівнювати Hibernate runtime metadata з каталогом PostgreSQL для типів, довжин, nullability, precision/scale і власників writable mappings; UNIQUE звіряти з pg_constraint. Наявний аудит виконав ручну звірку, не стверджуючи автоматичну перевірку всього.

### M2 — MEDIUM: updatedAt може зменшитися при зсуві системного часу

- `src/main/java/com/medicalcenter/entity/Appointment.java:72`, `src/main/java/com/medicalcenter/entity/MedicalRecord.java:57`.
- Причина: callback порівнює now лише з createdAt, а не з попереднім updatedAt. Якщо createdAt < now < попереднього updatedAt, значення зменшиться, хоча SQL CHECK пройде.
- Доказ: безпосереднє порівняння логіки callback і V2 chk_*_updated; сценарій годинника окремим runtime-тестом не відтворювався.
- Наслідок: неточне сортування або інкрементальна синхронізація за updatedAt; монотонність не гарантована вимогою SQL CHECK.
- Виправлення: погодити семантику, використати max(now, previousUpdatedAt, createdAt) та окремі тести із контрольованим Clock/конкурентністю; bulk updates обробляти явно.

### L1 — LOW: не всі UNIQUE описані в JPA-метаданих

- `src/main/java/com/medicalcenter/entity/Role.java:18`, `User.java:16`, `Patient.java:16`, `Specialty.java:16`, `MedicalService.java:18`; V2 `uq_*`.
- Причина: @Column не має unique=true для природних ключів; фактичні обмеження у V2 існують.
- Наслідок: інструменти, що читають лише JPA metadata, не побачать цих обмежень; працездатність PostgreSQL та цілісність захищає БД.
- Рекомендація: за потреби документувати їх у метаданих і додати тест відповідності; не використовувати Hibernate DDL для зміни схеми.

### I1 — INFO: затверджений executable JAR ще не перевірений у production mode

- `pom.xml:42`–`:43`; README розділ поточного стану; попередній звіт 04.2.
- Перший запуск JAR завершувався відсутнім vaadin-dev-server; Maven dev-режим перевірявся раніше. У цьому аудиті production frontend bundle / JAR повторно не запускався.
- Наслідок: успішний package не підтверджує придатності JAR до розгортання. Рекомендація — окреме завдання на production bundle і end-to-end запуск.

## 8. Перевірки Git і міграцій

`shasum -a 256 -c docs/database/sql-checksums.sha256` — усі V1–V5 та чотири додаткові файли OK; `git diff --check` — без помилок. Усі поточні файли є untracked або intent-to-add, тому звичайний diff не включає untracked: їх переглянуто окремо; коміт/push відсутні. `.env`, target та Maven cache ігноруються. Програмний код не змінювався.

## 9. Висновок

**NOT READY** до репозиторіїв відповідно до критерію завдання, поки HIGH H1 не буде погоджено й усунуто або явно прийнято з конкретним контрактом точності та PostgreSQL/JPA регресійними тестами. M1/M2/L1 — окремі завдання технічного боргу. Аудит не реалізує їх без окремого погодження.
