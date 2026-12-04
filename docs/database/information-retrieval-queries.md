# Інформаційно-пошукові запити

Фактичний запуск: 2026-12-02, синтетична `medical_center_dev`; результати залежать від стану бази. Нижче наведено точні приклади з `scripts/sql/report_queries.sql`, а не SQL із користувацьким текстом. У застосунку параметри передаються окремо від SQL. Q04 у файлі використовує наступний день, інтерфейс підтримує вибрану дату. Q05 у представленні охоплює лише COMPLETED; адміністративна історія застосунку показує всі статуси через окрему проєкцію. Q06 і Q08 у файлі охоплюють усю історію, у модулі статистики ці показники обмежені вибраним періодом. Q07 рахує лише COMPLETED.

## Q01 — Пошук пацієнтів

Таблиці та представлення: `patients`.

Пошук активних пацієнтів за прізвищем або точною карткою; сторінка /patients.
Параметри прикладу: Демо або MC-000001. Фактичний результат: 100 рядків.

```sql
SELECT id,card_number,last_name,first_name,birth_date,phone FROM patients
WHERE is_active AND (last_name ILIKE '%Демо%' OR card_number='MC-000001')
ORDER BY last_name,first_name,id;
```

## Q02 — Лікарі за спеціальністю

Таблиці та представлення: `doctors, specialties`.

Пошук активних лікарів певної спеціальності; /doctors.
Параметри прикладу: Кардіологія. Фактичний результат: 2 рядки.

```sql
SELECT d.id,d.last_name,d.first_name,s.name AS specialty FROM doctors d
JOIN specialties s ON s.id=d.specialty_id WHERE d.is_active AND s.name='Кардіологія'
ORDER BY d.last_name,d.first_name;
```

## Q03 — Послуги лікаря

Таблиці та представлення: `doctor_services, medical_services, doctors, users`.

Перелік активних послуг активного лікаря; профіль лікаря.
Параметри прикладу: demo_doctor_01. Фактичний результат: 3 рядки.

```sql
SELECT m.id,m.name,m.price,m.duration_minutes FROM doctor_services ds
JOIN medical_services m ON m.id=ds.service_id JOIN doctors d ON d.id=ds.doctor_id
JOIN users u ON u.id=d.user_id
WHERE ds.is_active AND m.is_active AND d.is_active AND u.username='demo_doctor_01'
ORDER BY m.name;
```

## Q04 — Розклад на день

Таблиці та представлення: `v_appointment_schedule (appointments, patients, doctors, medical_services)`.

Розклад наступного дня клініки; /appointments.
Параметри прикладу: наступна дата Europe/Kyiv. Фактичний результат: 52 рядки.

```sql
WITH day AS (SELECT (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Kyiv')::date + 1 AS d)
SELECT v.* FROM v_appointment_schedule v CROSS JOIN day
WHERE v.start_at >= (day.d::timestamp AT TIME ZONE 'Europe/Kyiv')
  AND v.start_at < ((day.d+1)::timestamp AT TIME ZONE 'Europe/Kyiv')
ORDER BY v.start_at,v.doctor_id;
```

## Q05 — Адміністративна історія

Таблиці та представлення: `v_patient_visit_history, patients`.

Історія завершених відвідувань без клінічних текстів; історія пацієнта.
Параметри прикладу: MC-000001. Фактичний результат: 5 рядків.

```sql
SELECT v.* FROM v_patient_visit_history v JOIN patients p ON p.id=v.patient_id
WHERE p.card_number='MC-000001' ORDER BY v.start_at DESC;
```

## Q06 — Робота лікарів

Таблиці та представлення: `v_doctor_statistics (doctors, appointments)`.

Уся історія лікаря, включаючи нуль; статистика за періодом використовує окрему вибірку /statistics.
Параметри прикладу: немає. Фактичний результат: 13 рядків.

```sql
SELECT * FROM v_doctor_statistics ORDER BY completed_appointments DESC,doctor_id;
```

## Q07 — Популярність послуг

Таблиці та представлення: `medical_services, appointments`.

Кількість завершених прийомів кожної послуги, включно з нульовими; /statistics.
Параметри прикладу: немає. Фактичний результат: 21 рядок.

```sql
SELECT s.id,s.name,COUNT(a.id) AS completed_count FROM medical_services s
LEFT JOIN appointments a ON a.service_id=s.id AND a.status='COMPLETED'
GROUP BY s.id,s.name ORDER BY completed_count DESC,s.name;
```

## Q08 — Вартість завершених прийомів

Таблиці та представлення: `appointments`.

Сума історичних цін завершених прийомів, не оплата; /statistics.
Параметри прикладу: немає. Фактичний результат: 226650.00 грн.

```sql
SELECT COALESCE(SUM(price_at_booking),0::numeric) AS completed_appointment_value
FROM appointments WHERE status='COMPLETED';
```

## Q09 — Пацієнти без завершених відвідувань

Таблиці та представлення: `patients, appointments`.

Пацієнти без завершених відвідувань за всю історію; /statistics.
Параметри прикладу: немає. Фактичний результат: 1 рядок.

```sql
SELECT p.id,p.card_number,p.last_name,p.first_name FROM patients p
WHERE NOT EXISTS (SELECT 1 FROM appointments a WHERE a.patient_id=p.id AND a.status='COMPLETED')
ORDER BY p.last_name,p.first_name;
```

## Q10 — Динаміка за місяцями і статусами

Таблиці та представлення: `appointments`.

Кількість прийомів за локальним місяцем клініки та статусом; /statistics.
Параметри прикладу: немає. Фактичний результат: 7 рядків.

```sql
SELECT date_trunc('month',start_at AT TIME ZONE 'Europe/Kyiv')::date AS month,
       status,COUNT(*) AS appointment_count FROM appointments
GROUP BY 1,2 ORDER BY 1,2;
```

## План Q06

`EXPLAIN` у `medical_center_dev`: Sort → HashAggregate → Hash Right Join → Seq Scan appointments та doctors. Це оцінений план, без виміряного часу; на інших обсягах план може відрізнятися.
