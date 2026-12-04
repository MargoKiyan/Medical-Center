# Medical Center - Медичний центр
## Киян Маргарита ІПЗ-31

Навчальна інформаційна система приватного багатопрофільного медичного центру
для курсової роботи з проєктування й адміністрування баз даних.
Основна СУБД — PostgreSQL. Застосунок призначений для локальної навчальної демонстрації.

## Розгортання для локальної демонстрації

1. Встановіть Docker Desktop/Engine з Compose. Створіть локальний `.env` із `.env.example` і задайте власний `DB_PASSWORD`; не додавайте файл до Git.
2. Для двох контейнерів виконайте `docker compose --profile container up -d --build --wait`. Застосунок буде на `http://localhost:8080`, PostgreSQL прив’язано тільки до `127.0.0.1:5432`. Для іншого порту задайте `APP_PORT` або `DB_PORT` у локальному середовищі.
3. При першому старті Flyway застосовує V1–V5. База не містить користувачів; окреме одноразове наповнення синтетичними даними та створення першого адміністратора описані в [інструкції розгортання](docs/development/deployment-guide.md). Не запускайте demo SQL повторно.
4. Для IDE запускайте `docker compose up -d --wait db` і застосунок з JDK 27 та змінними `DB_URL`, `DB_USER`, `DB_PASSWORD`; Compose `.env` сам по собі не передає їх локальному Java-процесу.

ER-діаграма: [SVG](docs/database/medical_center_erd.svg).

| Роль | Основні можливості |
|---|---|
| ADMIN | Адміністрування, довідники, графіки, запис, адміністративна історія та статистика. |
| RECEPTIONIST | Пацієнти, перегляд довідників і графіків, запис та адміністративна історія. |
| DOCTOR | Власні графіки та прийоми, завершення консультації та власні медичні записи. |

REST-ресурси: `/api/users`, `/api/patients`, `/api/doctors`, `/api/specialties`, `/api/services`, `/api/schedules`, `/api/appointments`, `/api/medical-records`, `/api/statistics`. Запити запису потребують сесії та CSRF. Для перевірки з JDK 27 використовуйте `./mvnw -Dspring.test.context.cache.maxSize=8 clean verify` із DB_URL окремої тестової PostgreSQL-бази. Production JAR: `./mvnw -Pproduction -DskipTests package`, далі `java -jar target/medical-center-0.0.1-SNAPSHOT.jar` із налаштованими DB_URL/DB_USER/DB_PASSWORD.

Система навчальна: для реального впровадження потрібні HTTPS, керування секретами та привілеями, резервування й аудит доступу. Облік оплат відсутній.

## Стек і архітектура

Java 27, Spring Boot 4.2.0, Maven 3.9.11 через Wrapper, Vaadin Flow 25.3.7,
Spring Data JPA, Hibernate ORM, Jakarta Persistence/Validation, Spring Security,
Flyway з PostgreSQL-модулем, PostgreSQL JDBC, PostgreSQL 17, Docker Compose, Git.
JUnit надається Spring Boot Test. Hibernate/Security/Flyway управляються Boot BOM;
Vaadin — окремим BOM. H2 має test scope, не потрапляє до робочого JAR.

Модульний моноліт: Vaadin та REST → спільні services → repositories → Hibernate/Jakarta Persistence → PostgreSQL.
Серверні Vaadin-компоненти не викликають власний REST через HTTP. Security увімкнено; базову інтеграцію Vaadin і HTTP-автентифікації перевірено.
