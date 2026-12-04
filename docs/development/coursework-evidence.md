# Перевірені матеріали для пояснювальної записки

## 4.3.1 Реалізація структури та доступу до даних

Фізична схема й обмеження: міграції [V1–V5](../../src/main/resources/db/migration/), [реляційна модель](../database/relational-model.md), [ER-діаграма SVG](../database/medical_center_erd.svg) та [перевірка БД](../database/database-verification.md). Реалізовано десять таблиць предметної моделі, десять Hibernate-сутностей, ключ `DoctorServiceId`, десять основних Spring Data JPA репозиторіїв; Jakarta Persistence/JPA відображають існуючу PostgreSQL-схему, Hibernate використовує validate. Складений зовнішній ключ прийому вказує на призначену лікарю послугу. Повторний аудит і межі: [hibernate-final-audit.md](hibernate-final-audit.md).

Використаний стек: Java 27, Spring Boot 4.2.0, Vaadin Flow 25.3.7, Hibernate ORM 7.4.15.Final, pgJDBC 42.7.14, PostgreSQL 17.12, Flyway, Spring Security, Maven 3.9.11. REST і Vaadin звертаються до спільних Spring-сервісів; бізнес-логіка та транзакції розміщені на сервісному рівні.

## 4.3.2 Тестування та локальне розгортання

PostgreSQL integration tests використовують окрему тестову БД, Hibernate schema validation і Flyway. Результати, Docker та межі підтвердження: [final-verification.md](final-verification.md). Інструкції локального запуску та підготовки даних: [deployment-guide.md](deployment-guide.md). Необхідні ілюстрації й порядок їх отримання: [screenshots/README.md](../screenshots/README.md). Статусні та рольові сценарії, захист CSRF і протоколи блокування описано в [security-design.md](security-design.md) і [business-rules.md](business-rules.md).

## 4.3.3 Інформаційно-пошукові запити

Точні запити Q01–Q10, призначення, параметри, фактичні кількості рядків на синтетичній БД та приклад оціненого плану містить [information-retrieval-queries.md](../database/information-retrieval-queries.md). Календарна зона — Europe/Kyiv, періодні вибірки напіввідкриті; Q07 враховує COMPLETED, а сума Q08 відображає зафіксовану вартість, не оплату. Адміністративна історія не включає клінічного тексту.

## Уточнення 15.1

Виправлені рольові кабінети перевірено в браузері. Ініціалізація першого адміністратора та окремого навчального набору використовує пароль, заданий оператором, і BCrypt; перевірено авторизацію та створення наступного користувача. Чисту копію кандидатів зібрано й запущено у двох контейнерах; [підтверджені результати](final-verification.md). Для доступних у клоні SQL використовується `published-sql-checksums.sha256`; історичний перелік контрольних сум залишено без змін.

Редизайн № 15.2 проходить окрему перевірку. [Поточний стан перевірки UI/UX](ui-ux-verification.md).
