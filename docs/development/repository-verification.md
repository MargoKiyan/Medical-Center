# Фінальна перевірка Spring Data JPA — № 05.4

Дата: 2026-12-02. **Статус: READY WITH MINOR ISSUES** для окремо погодженого
наступного етапу сервісного шару. Перевірено 10 репозиторіїв; production-код,
схему та міграції під час перевірки не змінено.

## Репозиторії і призначення методів

| Репозиторій та тип ID | Методи понад успадковані JpaRepository | Призначення |
|---|---|---|
| RoleRepository — Role, Long | findByName | роль за UserRole |
| UserRepository — User, Long | findByUsername, existsByUsername, findAllByActive | нормалізований логін, існування, сторінка активних/неактивних; username lookup із EntityGraph role |
| SpecialtyRepository — Specialty, Long | findByName, existsByName, findAllByOrderByNameAsc | пошук, перевірка назви, впорядкований довідник |
| PatientRepository — Patient, Long | findByCardNumber, existsByCardNumber, findAllByActive, findByLastNameContainingIgnoreCaseAndActive | картка, активність, сторінковий пошук прізвища |
| DoctorRepository — Doctor, Long | findByUser_Id, existsByUser_Id, findAllByActive, findBySpecialty_IdAndActive, findByLastNameContainingIgnoreCaseAndActive | профіль облікового запису; сторінки за активністю, спеціальністю та прізвищем із EntityGraph specialty |
| MedicalServiceRepository — MedicalService, Long | findByName, existsByName, findAllByActive, findByNameContainingIgnoreCaseAndActive | назва, активність і сторінковий пошук послуг |
| DoctorServiceRepository — DoctorService, DoctorServiceId | findByDoctor_Id, findByMedicalService_Id, findByDoctor_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue, findByMedicalService_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue | комбінації за лікарем/послугою та доступні за трьома ознаками активності; findById/existsById — успадковані |
| DoctorScheduleRepository — DoctorSchedule, Long | findByDoctor_IdAndWorkDateOrderByStartTimeAsc, findByDoctor_IdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc, existsByDoctor_IdAndWorkDateAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual, existsByDoctor_IdAndWorkDateAndStartTimeLessThanAndEndTimeGreaterThan | графіки дати/діапазону, повне входження й перетин |
| AppointmentRepository — Appointment, Long | findByPatient_Id, findByDoctorService_Doctor_Id, findByDoctorService_MedicalService_Id, findByStatus, findByPatient_IdAndStatus, findByDoctorService_Doctor_IdAndStatus | сторінкова фільтрація прийомів |
| AppointmentRepository | findByStartAtGreaterThanEqualAndStartAtLessThan, findByDoctorService_Doctor_IdAndStartAtGreaterThanEqualAndStartAtLessThan, findByStartAtLessThanAndEndAtGreaterThan, findByDoctorService_Doctor_IdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan | [from,to) за початком та окремо перетин інтервалів |
| AppointmentRepository | existsDoctorConflict, existsPatientConflict, existsDoctorConflictExcludingAppointment, existsPatientConflictExcludingAppointment, existsByPatient_Id, existsByDoctorService_Doctor_Id | конфлікти з/без власного ID та наявність історії |
| MedicalRecordRepository — MedicalRecord, Long | findByAppointment_Id, existsByAppointment_Id, findByAppointment_Patient_Id, findByAppointment_DoctorService_Doctor_Id, findByAppointment_Patient_IdAndAppointment_DoctorService_Doctor_Id, findByAppointment_IdAndAppointment_DoctorService_Doctor_Id | запис за прийомом, сторінки історії та обмежений doctorId lookup; не авторизація |

Усі 10 інтерфейсів ініціалізуються Spring. DoctorServiceId — правильний складений
ID; JPQL використовує зв’язані параметри. DoctorScheduleRepository використовує
параметризований SpEL/JPQL cast із LocalTime ISO-тексту до LocalTime: це обхід
підтвердженого зсуву параметрів derived query за Hibernate JDBC UTC. Для Instant
параметри залишаються типом Instant. JPQL конфліктів використовує типізовані enum
CANCELLED/NO_SHOW та `< requestedEnd AND > requestedStart`, узгоджено з V2 EXCLUDE.

## Асоціації, сторінки та SQL

Перевірені EntityGraph: User→role; Doctor→specialty; Appointment→patient,
doctorService, doctor і medicalService; MedicalRecord→appointment і ті самі
асоціації. `RepositoryFetchPlanPostgresTest` увімкнув Hibernate statistics в
ізольованих тестах: username+role — 1 statement; сторінка лікарів та сторінки
прийомів/записів із count — по 2 statements. Для двох рядків історії прийомів та
записів доступ до передбачених асоціацій не додав SQL: лише сторінка та count.
Перевірено, що doctor.user і appointment.createdBy залишаються незавантаженими
у цих сценаріях. User lookup навмисно завантажує User та його role для майбутньої
автентифікації. Це вимірювання конкретних сторінок і фікстур, а не доказ
відсутності N+1 для всіх майбутніх сервісів або UI.

Сторінкові методи приймають Pageable: сортування не додається автоматично.
Сервіс повинен передавати `startAt,id` для прийомів і `appointment.startAt,id`
для записів; для інших сторінок — основний критерій та id. Існуючі тести перевіряють
count і сторінки з таким сортуванням. Невпорядкований Pageable сам по собі не
гарантує детермінованого порядку. Пошук прізвищ перевірено з locale тестової БД
`en_US.utf8` і буквальними `%`/`_`; інші collation не перевірялися.

## Фактичні перевірки

`./mvnw clean verify` на OpenJDK 27.0.1.1, Maven 3.9.11, PostgreSQL 17.12,
`medical_center_entity_test`: BUILD SUCCESS, Hibernate `ddl-auto=validate`.
Surefire: **227 тестів, 0 failures, 0 errors, 0 skipped**, у т. ч. 6 нових
перевірок fetch plan і попередні 221; 26 XML-звітів. Failsafe не налаштовано,
його XML немає; інтеграційні тести виконано Surefire на PostgreSQL, не H2.

| Окрема JVM | DoctorScheduleRepository + AppointmentRepository | Результат |
|---|---:|---|
| UTC | 8 + 26 | 34 успішні, 0 помилок, 0 пропущених |
| Europe/Berlin | 8 + 26 | 34 успішні, 0 помилок, 0 пропущених |
| Europe/Kyiv | 8 + 26 | 34 успішні, 0 помилок, 0 пропущених |
| America/New_York | 8 + 26 | 34 успішні, 0 помилок, 0 пропущених |

ZoneId.systemDefault перевірявся в кожному окремому JVM. Це повторні запуски,
не додаткові унікальні тести загального verify. Включено всі чотири активні
статуси, мікросекундні Instant, верхню виключну межу, суміжність, конфлікти,
виключення поточного ID та LocalTime-запити. Тестові транзакції відкочуються;
послідовності identity тестової БД можуть просуватися.

`shasum -a 256 -c docs/database/sql-checksums.sha256` — V1–V5 OK;
`git diff --check` — без помилок. `git status --short`: до цього завдання файли
переважно untracked або intent-to-add, тому звичайний diff не охоплює untracked;
джерела прочитано окремо. Основну і demo БД не змінювали. Commit/push не виконано.

## Проблеми та межі

Підтверджених дефектів перевірених методів не виявлено. Два JPQL cast для TIME
залишаються залежними від Hibernate/діалекту й перевірені на поточному стеку,
а не на довільній версії. Застаріле Mockito/JDK dynamic-agent warning і production
Vaadin JAR без окремої production bundle перевірки — наявний технічний борг.
Репозиторії наслідують стандартні JpaRepository delete-методи; нових delete чи
bulk методів не додано, і сервіс повинен дотримуватися правил архівування.

## Рекомендації для сервісів

- Визначити транзакційні межі та узгоджений порядок блокування при бронюванні,
  перенесенні, деактивації та зміні графіків. SELECT-конфлікт сам по собі не
  усуває гонку; PostgreSQL EXCLUDE залишається останнім бар’єром.
- Перевіряти активність пацієнта, лікаря, послуги та зв’язку, роль користувача,
  допустимість інтервалів, межі графіка і виключення власного графіка при редагуванні.
- Валідувати переходи статусів і атомарність завершення прийому/медичного запису;
  нормалізувати логін; приводити календарні дати Europe/Kyiv до Instant меж [from,to).
- Ідентичність лікаря брати з контексту автентифікації та реалізувати авторизацію
  медичних даних. Параметр doctorId сам по собі не авторизує доступ.
- Обробляти SQLSTATE/імена обмежень PostgreSQL, у т. ч. 23P01/23505/23503,
  керувати rollback, валідувати null/порядок/точність параметрів та задавати Sort.

**READY WITH MINOR ISSUES**: рівень доступу перевірений у визначених межах;
перелічені правила є наступним етапом, а не реалізованим функціоналом.
