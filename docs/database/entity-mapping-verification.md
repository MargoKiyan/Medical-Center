# Перевірка відповідності Hibernate mapping — № 04.7

Дата: 2026-12-02. Незалежний очікуваний контракт у `src/test/resources/entity-mapping-contract.txt` вручну зіставлений із V1/V2 та правилами ORM; він не генерується з Java-анотацій під час тесту. Результати нижче отримано на ізольованій PostgreSQL 17.12 `medical_center_entity_test`, Hibernate 7.4.15.Final.

## Матриця 72 стовпців

`!` = NOT NULL, `?` = nullable; `pk`, `uq`, `fk` — членство у фізичному обмеженні, `pk` для простого id також означає IDENTITY. `id.*` — поле @EmbeddedId. Для асоціації наведено тип Java-сутності, фізичний тип FK — bigint.

| Таблиця | SQL-стовпець | Java-атрибут | Java-тип | SQL-тип | Обов’язковість | Додаткові властивості | Результат |
|---|---|---|---|---|---|---|---|
| roles | id | Role.id | Long | bigint | NOT NULL | pk | OK |
| roles | name | Role.name | UserRole | varchar30 | NOT NULL | uq | OK |
| roles | description | Role.description | String | varchar255 | NULL | — | OK |
| users | id | User.id | Long | bigint | NOT NULL | pk | OK |
| users | username | User.username | String | varchar50 | NOT NULL | uq | OK |
| users | password_hash | User.passwordHash | String | varchar255 | NOT NULL | — | OK |
| users | role_id | User.role | Role | bigint | NOT NULL | fk | OK |
| users | is_active | User.active | Boolean | boolean | NOT NULL | — | OK |
| users | created_at | User.createdAt | Instant | timestamptz | NOT NULL | — | OK |
| patients | id | Patient.id | Long | bigint | NOT NULL | pk | OK |
| patients | card_number | Patient.cardNumber | String | varchar24 | NOT NULL | uq | OK |
| patients | last_name | Patient.lastName | String | varchar100 | NOT NULL | — | OK |
| patients | first_name | Patient.firstName | String | varchar100 | NOT NULL | — | OK |
| patients | middle_name | Patient.middleName | String | varchar100 | NULL | — | OK |
| patients | birth_date | Patient.birthDate | LocalDate | date | NOT NULL | — | OK |
| patients | gender | Patient.gender | Gender | varchar20 | NULL | — | OK |
| patients | phone | Patient.phone | String | varchar20 | NOT NULL | — | OK |
| patients | email | Patient.email | String | varchar254 | NULL | — | OK |
| patients | address | Patient.address | String | varchar255 | NULL | — | OK |
| patients | created_at | Patient.createdAt | Instant | timestamptz | NOT NULL | — | OK |
| patients | is_active | Patient.active | Boolean | boolean | NOT NULL | — | OK |
| specialties | id | Specialty.id | Long | bigint | NOT NULL | pk | OK |
| specialties | name | Specialty.name | String | varchar100 | NOT NULL | uq | OK |
| specialties | description | Specialty.description | String | text | NULL | — | OK |
| doctors | id | Doctor.id | Long | bigint | NOT NULL | pk | OK |
| doctors | user_id | Doctor.user | User | bigint | NOT NULL | uq,fk | OK |
| doctors | specialty_id | Doctor.specialty | Specialty | bigint | NOT NULL | fk | OK |
| doctors | last_name | Doctor.lastName | String | varchar100 | NOT NULL | — | OK |
| doctors | first_name | Doctor.firstName | String | varchar100 | NOT NULL | — | OK |
| doctors | middle_name | Doctor.middleName | String | varchar100 | NULL | — | OK |
| doctors | phone | Doctor.phone | String | varchar20 | NULL | — | OK |
| doctors | email | Doctor.email | String | varchar254 | NULL | — | OK |
| doctors | hire_date | Doctor.hireDate | LocalDate | date | NOT NULL | — | OK |
| doctors | qualification | Doctor.qualification | String | text | NULL | — | OK |
| doctors | is_active | Doctor.active | Boolean | boolean | NOT NULL | — | OK |
| medical_services | id | MedicalService.id | Long | bigint | NOT NULL | pk | OK |
| medical_services | name | MedicalService.name | String | varchar150 | NOT NULL | uq | OK |
| medical_services | description | MedicalService.description | String | text | NULL | — | OK |
| medical_services | price | MedicalService.price | BigDecimal | numeric10,2 | NOT NULL | — | OK |
| medical_services | duration_minutes | MedicalService.durationMinutes | Integer | integer | NOT NULL | — | OK |
| medical_services | is_active | MedicalService.active | Boolean | boolean | NOT NULL | — | OK |
| doctor_services | doctor_id | DoctorService.id.doctorId | Long | bigint | NOT NULL | pk,fk | OK |
| doctor_services | service_id | DoctorService.id.serviceId | Long | bigint | NOT NULL | pk,fk | OK |
| doctor_services | is_active | DoctorService.active | Boolean | boolean | NOT NULL | — | OK |
| doctor_schedules | id | DoctorSchedule.id | Long | bigint | NOT NULL | pk | OK |
| doctor_schedules | doctor_id | DoctorSchedule.doctor | Doctor | bigint | NOT NULL | fk | OK |
| doctor_schedules | work_date | DoctorSchedule.workDate | LocalDate | date | NOT NULL | — | OK |
| doctor_schedules | start_time | DoctorSchedule.startTime | LocalTime | time0 | NOT NULL | — | OK |
| doctor_schedules | end_time | DoctorSchedule.endTime | LocalTime | time0 | NOT NULL | — | OK |
| appointments | id | Appointment.id | Long | bigint | NOT NULL | pk | OK |
| appointments | patient_id | Appointment.patient | Patient | bigint | NOT NULL | fk | OK |
| appointments | doctor_id | Appointment.doctorService | DoctorService | bigint | NOT NULL | fk | OK |
| appointments | service_id | Appointment.doctorService | DoctorService | bigint | NOT NULL | fk | OK |
| appointments | created_by | Appointment.createdBy | User | bigint | NOT NULL | fk | OK |
| appointments | start_at | Appointment.startAt | Instant | timestamptz | NOT NULL | — | OK |
| appointments | end_at | Appointment.endAt | Instant | timestamptz | NOT NULL | — | OK |
| appointments | price_at_booking | Appointment.priceAtBooking | BigDecimal | numeric10,2 | NOT NULL | — | OK |
| appointments | status | Appointment.status | AppointmentStatus | varchar20 | NOT NULL | — | OK |
| appointments | notes | Appointment.notes | String | text | NULL | — | OK |
| appointments | cancellation_reason | Appointment.cancellationReason | String | text | NULL | — | OK |
| appointments | created_at | Appointment.createdAt | Instant | timestamptz | NOT NULL | — | OK |
| appointments | updated_at | Appointment.updatedAt | Instant | timestamptz | NOT NULL | — | OK |
| medical_records | id | MedicalRecord.id | Long | bigint | NOT NULL | pk | OK |
| medical_records | appointment_id | MedicalRecord.appointment | Appointment | bigint | NOT NULL | uq,fk | OK |
| medical_records | complaints | MedicalRecord.complaints | String | text | NULL | — | OK |
| medical_records | anamnesis | MedicalRecord.anamnesis | String | text | NULL | — | OK |
| medical_records | examination_results | MedicalRecord.examinationResults | String | text | NOT NULL | — | OK |
| medical_records | diagnosis | MedicalRecord.diagnosis | String | text | NULL | — | OK |
| medical_records | recommendations | MedicalRecord.recommendations | String | text | NULL | — | OK |
| medical_records | notes | MedicalRecord.notes | String | text | NULL | — | OK |
| medical_records | created_at | MedicalRecord.createdAt | Instant | timestamptz | NOT NULL | — | OK |
| medical_records | updated_at | MedicalRecord.updatedAt | Instant | timestamptz | NOT NULL | — | OK |

## Як перевірено

- Незалежний контракт 72 рядків порівнюється з `information_schema.columns` і `pg_constraint`: фізичні назви/тип, nullable, VARCHAR length, NUMERIC precision/scale, datetime precision, identity та участь у PK/UNIQUE/FK; фактичні відмінності показують таблицю, колонку, властивість, expected/actual. Тип `text` перевірено саме як PostgreSQL text, не oid/varchar.
- JPA metamodel підтверджує Entity; Java Reflection перевіряє тип поля/embedded поля. Hibernate `SessionFactoryImplementor → EntityPersister` перевіряє фактичну таблицю та колонки властивості. Hibernate `ddl-auto=validate` окремо перевіряє сумісність схеми під час запуску. Колонки ідентифікатора перевірено через `getIdentifierColumnNames()`.
- Каталог pg_constraint перевіряє всі 10 FK з порядком складових і таблицею/стовпцями призначення, включно з одним складеним FK. Складений PK перевірено впорядковано. Для дев’яти простих ID перевірено GenerationType.IDENTITY та фізичний is_identity; @EmbeddedId/@MapsId перевірено явно.
- Для Hibernate property insert/update flags і колонок перевірено відсутність дубльованих writable властивостей; @MapsId/embedded identifier обробляється як derived ID і перевіряється окремо, а не як незалежний дубль. Перевірено LAZY/optional=false, @OneToOne unique, відсутність REMOVE/ALL у цих зв’язках. FK membership і складений FK звірено із каталогом.
- Три enum через EnumType.STRING і дозволені CHECK-значення з `pg_get_constraintdef`; BigDecimal і @Column precision=10/scale=2 для двох цін; @JdbcTypeCode(LOCAL_TIME), @SecondPrecision і @MicrosecondPrecision, `createdAt.updatable=false` перевірено reflection. Точність системних часових міток та фактична поведінка часу і TEXT перевірені наявними поведінковими PostgreSQL-тестами.
- Негативні тести компаратора підставляють підроблені type/length/nullability/precision і доводять наявність повідомлення про відмінність, не змінюючи production-код.

## Межі автоматизації та ручна перевірка

Тест перевіряє фізичні nullability/length/precision окремо від Hibernate колонок і schema validation. Він **не порівнює для кожної колонки** ефективні Hibernate nullability/length/precision з фізичним каталогом, не зіставляє тип кожного FK Java-об’єкта з ціллю каталогу автоматично та не виводить повні JDBC type descriptors для всіх властивостей. Вони зіставлені вручну з V1 і вихідними полями; `@Column(unique=true)` не вимагається для кожного SQL UNIQUE, оскільки джерелом схеми є Flyway. JDBC-типи TIME/Instant, enum, TEXT і грошові поля мають додаткові поведінкові тести. Перевірка дубльованих writer property окремо від derived ID не є формальним доказом усіх можливих Hibernate внутрішніх selectable mappings; schema validation і успішний startup/тести є додатковими свідченнями.

Зіставлення вручну також підтвердило ціль `User.role→roles`, `Doctor.user→users`, `Doctor.specialty→specialties`, `DoctorService.doctor→doctors`, `DoctorService.medicalService→medical_services`, `DoctorSchedule.doctor→doctors`, `Appointment.patient→patients`, `Appointment.createdBy→users`, `Appointment.doctorService→doctor_services` і `MedicalRecord.appointment→appointments`. Фізичне збереження і значення UNIQUE забезпечуються SQL; відсутність дубльованих анотацій SQL UNIQUE не є дефектом.

## Результати

`./mvnw clean verify` на JDK 27: BUILD SUCCESS; Surefire 136 тестів, 0 failures, 0 errors, 0 skipped; новий `EntityMappingContractPostgresTest` — 8 успішних тестів. Hibernate schema validation — успішна, JPA metamodel містить десять сутностей. Failsafe у проєкті не налаштовано, окремих звітів Failsafe немає; інтеграційні тести виконано Surefire на PostgreSQL, не H2.

Розбіжностей у перевірених властивостях не виявлено; межі автоматичного охоплення зазначено вище. До production-коду та схеми змін не вносили. Старе попередження Mockito/JDK про dynamic agent залишається.
