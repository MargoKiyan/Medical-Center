# Реляційна модель



База даних повинна містити десять предметних таблиць та 72 атрибути.

### roles

Атрибути: id, name, description.

### users

Атрибути: id, username, password_hash, role_id, is_active, created_at.

### patients

Атрибути: id, card_number, last_name, first_name, middle_name, birth_date, gender, phone, email, address, created_at, is_active.

### specialties

Атрибути: id, name, description.

### doctors

Атрибути: id, user_id, specialty_id, last_name, first_name, middle_name, phone, email, hire_date, qualification, is_active.

### medical_services

Атрибути: id, name, description, price, duration_minutes, is_active.

### doctor_services

Атрибути: doctor_id, service_id, is_active.

Первинний ключ: (doctor_id, service_id).

### doctor_schedules

Атрибути: id, doctor_id, work_date, start_time, end_time.

### appointments

Атрибути: id, patient_id, doctor_id, service_id, created_by, start_at, end_at, price_at_booking, status, notes, cancellation_reason, created_at, updated_at.

### medical_records

Атрибути: id, appointment_id, complaints, anamnesis, examination_results, diagnosis, recommendations, notes, created_at, updated_at.

Не додавай нові атрибути або предметні таблиці без погодження.

Службова таблиця Flyway не враховується до десяти предметних таблиць.

## 8. Зв’язки між таблицями

Забезпеч відповідність таким кардинальностям:

- roles → users: 1:0..N;
- users → doctors: 1:0..1;
- specialties → doctors: 1:0..N;
- doctors → doctor_services: 1:0..N;
- medical_services → doctor_services: 1:0..N;
- doctors → doctor_schedules: 1:0..N;
- patients → appointments: 1:0..N;
- doctor_services → appointments: 1:0..N;
- users → appointments: 1:0..N;
- appointments → medical_records: 1:0..1.

Особливу увагу приділи таблиці doctor_services.

Вона має складений первинний ключ:

```sql
PRIMARY KEY (doctor_id, service_id)
```

Таблиця appointments повинна посилатися на неї через складений зовнішній ключ:

```sql
FOREIGN KEY (doctor_id, service_id)
REFERENCES doctor_services (doctor_id, service_id)
```

Не замінюй складений ключ двома незалежними зовнішніми ключами.

Цей механізм гарантує існування допустимої комбінації лікаря та медичної послуги.


## Статус звіряння

SVG із Downloads містить ті самі 10 сутностей і 72 атрибути та складений FK appointments → doctor_services. Оригінал SVG і супровідний PDF скопійовано без змін; PDF окремо не аналізувався. Файли .drawio і .png відсутні. Типи, довжини та точні SQL-обмеження залишаються непідтвердженими до отримання V1–V5. SQL-схему за діаграмою не генеровано.

## Звіряння після отримання архіву (завдання № 02)

Оригінальні V1–V5 інтегровано без змін. V1 містить ті самі назви та порядок полів,
що наведені вище; разом 72 атрибути. Перевірено nullability за SVG:
patients.gender необов’язковий; doctors.user_id та medical_records.examination_results обов’язкові.
Типи й довжини тепер визначає V1. Composite PK doctor_services та composite FK
appointments збережено. У V2 btree_gist створюється до трьох GiST EXCLUDE;
діапазони [) допускають суміжні інтервали. V3 містить 10 окремих B-tree індексів.
V4 створює три погоджені VIEW, V5 — 3 ролі та 7 спеціальностей.
Статична перевірка не замінює фактичного виконання; результат сервера — у database-verification.md.
