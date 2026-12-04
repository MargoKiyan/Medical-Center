# Джерела документації Medical Center

Дата звернення до джерел: **2026-12-02** (Europe/Berlin). Реєстр описує фактичний обсяг читання, а не повне опрацювання всіх специфікацій.

## Офіційні специфікації

### The Java Language Specification

- Автор / організація: Oracle; James Gosling та співавтори.
- URL: [The Java Language Specification](https://docs.oracle.com/en/java/javase/27/docs/specs/jls/index.html).
- Версія / дата: Java SE 27; 2026-08-03.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступний зміст специфікації; повний текст усіх розділів не прочитано.
- Призначення й компоненти: Синтаксис і система типів; Java-класи наступних етапів. Preview не застосовувати.
- Застереження: Орієнтуватися саме на редакцію 27.

### Java SE 27 API Specification

- Автор / організація: Oracle.
- URL: [Java SE 27 API Specification](https://docs.oracle.com/en/java/javase/27/docs/api/index.html).
- Версія / дата: Java SE/JDK 27.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступний огляд модулів; усі класи не опрацьовано.
- Призначення й компоненти: Нормативне джерело для LocalDate, LocalTime, Instant і BigDecimal у майбутніх mappings.
- Застереження: Не підміняти API іншої версії; Java-сутностей у завданні № 02 немає.

## Документація технологій

### Spring Web Services Reference Documentation

- Автор / організація: Spring; Arjen Poutsma та співавтори.
- URL: [Spring Web Services Reference Documentation](https://docs.spring.io/spring-ws/docs/current/reference/html/).
- Версія / дата: 5.1.0; 2026-11-17.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступна; переглянуто огляд SOAP/XML та contract-first підхід.
- Призначення й компоненти: Архітектурне розмежування SOAP та REST; залежність Spring-WS не додавалася.
- Застереження: Не плутати зі Spring MVC; current є змінним URL.

### Java HTTP Client

- Автор / організація: OpenJDK.
- URL: [Java HTTP Client](https://openjdk.org/groups/net/httpclient/).
- Версія / дата: API стандартизовано в Java 11; сторінка містить матеріали різних версій.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Отримано через curl на попередньому кроці цієї роботи.
- Призначення й компоненти: Майбутні REST-тести GET/POST/PUT/DELETE, статусів, JSON і авторизації; без HTTP між Vaadin та власним REST.
- Застереження: Не використовувати застарілий incubator API; на поточному етапі клієнт не реалізовано.

### Annotated Controllers

- Автор / організація: Spring.
- URL: [Annotated Controllers](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller.html).
- Версія / дата: Spring Framework 7.1.0.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступна; прочитано опис annotation-based controllers.
- Призначення й компоненти: Першоджерело для майбутнього REST API через Spring MVC.
- Застереження: Приклади шаблонних views не вимагають переходу з Vaadin на JSP.

### Introduction to the Standard Directory Layout

- Автор / організація: Apache Software Foundation.
- URL: [Introduction to the Standard Directory Layout](https://maven.apache.org/guides/introduction/introduction-to-the-standard-directory-layout.html).
- Версія / дата: Версія/дата статті не вказана.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступна; прочитано стандартну структуру.
- Призначення й компоненти: src/main/java, src/main/resources, src/test; розміщення Flyway SQL у ресурсах.
- Застереження: src/main/webapp не потрібний для погодженого executable JAR.

### Web Application Structure

- Автор / організація: Sun Microsystems / Oracle.
- URL: [Web Application Structure](https://docs.oracle.com/cd/E19146-01/821-0790/abxft/index.html).
- Версія / дата: Sun Java System Web Server 7.0 Update 7.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступна; прочитано структуру WAR/WEB-INF.
- Призначення й компоненти: Історичний контекст пакування; README зберігає executable JAR.
- Застереження: Застаріла модель; web.xml, JSP та зовнішній сервер не впроваджуються.

## Архітектурні матеріали

### Java Web Applications — Architecture and Practices

- Автор / організація: MIT; Stephen Turner.
- URL: [Java Web Applications — Architecture and Practices](https://wikis.mit.edu/confluence/display/CSF/Java+Web+Applications+-+Architecture+and+Practices).
- Версія / дата: Остання зміна 2012-10-12.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступна; опрацьовано шари UI/Service/Data Access.
- Призначення й компоненти: Спільні services для Vaadin/REST; DI, транзакції сервісів, відсутність бізнес-логіки в контролерах; вимоги AGENTS.md.
- Застереження: Java 6, JSP і Oracle Database з прикладу не переносимо до проєкту.

## Навчальні статті

### Getting Started with Java

- Автор / організація: Dev.java / Oracle.
- URL: [Getting Started with Java](https://dev.java/learn/first-steps/first-java-code/getting-started/).
- Версія / дата: Дату публікації не встановлено.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступна; опрацьовано цикл компіляції та запуску.
- Призначення й компоненти: Аудит JDK, java/javac, JAVA_HOME і Maven runtime.
- Застереження: Загальні приклади не змінюють затверджену Java 27.

### Anatomy of a Java Web App

- Автор / організація: Atul Kabra, Info Planet.
- URL: [Anatomy of a Java Web App](https://www.infoplanet.in/learn/advanced-java/java-web-app-structure/).
- Версія / дата: Оновлено 2026-05-30.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Доступна; опрацьовано структуру і розподіл шарів.
- Призначення й компоненти: Допоміжне пояснення Maven-каталогів та архітектури; рішення звіряються з офіційними джерелами.
- Застереження: Навчальний матеріал нижчий за ТЗ та офіційну документацію.

### Deploying a Java Web App

- Автор / організація: Atul Kabra, Info Planet.
- URL: [Deploying a Java Web App](https://www.infoplanet.in/learn/advanced-java/deploy-java-web-app/).
- Версія / дата: Дату публікації не встановлено.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Текст отримано через curl на попередньому кроці цієї роботи.
- Призначення й компоненти: Executable JAR, профілі, зовнішні секрети; фінальна ціль — app+PostgreSQL у Compose.
- Застереження: Приклад Java 21 не замінює Java 27; Dockerfile застосунку відкладено.

## Відеоматеріали

### Flyway in Spring Boot: Step-by-Step tutorial with Maven (Beginner Friendly)

- Автор / організація: CyberJAR.
- URL: [Flyway in Spring Boot: Step-by-Step tutorial with Maven (Beginner Friendly)](https://www.youtube.com/watch?v=XnhTJmKjGSQ&t=174s).
- Версія / дата: Дату публікації не встановлено.
- Дата звернення: 2026-12-02.
- Доступність та обсяг: Лише HTML та oEmbed-метадані; субтитри повернули порожню відповідь. Повний зміст не опрацьовано.
- Призначення й компоненти: Потенційне навчальне пояснення Flyway; технічні висновки зі змісту відео не робилися.
- Застереження: Версії й кроки відео не підтверджено; джерело не використовується як доказ успішних міграцій.

## Пріоритет і застосування вимог

1. Погоджене ТЗ Medical Center.
2. Погоджена ER-модель та вихідні SQL-міграції.
3. Офіційна документація фактично використовуваних версій.
4. Архітектурні рекомендації.
5. Навчальні матеріали.

Розбіжності документуються до змін. Java 27, Boot 4.2.0, Vaadin 25.3.7 залишаються незмінними. Для поточного етапу використовуємо лише SQL/Flyway/PostgreSQL; REST, HTTP-клієнт, сервіси й UI не створюються. Повний архітектурний додаток: [architecture-addendum.md](development/architecture-addendum.md).

## Додаткове джерело середовища виконання

- Назва / організація: JDK 27, OpenJDK / Oracle.
- URL: [JDK 27](https://jdk.java.net/27/).
- Версія: OpenJDK 27.0.1.1 для macOS AArch64.
- Дата звернення: 2026-12-02.
- Статус: офіційну сторінку, дистрибутив і файл SHA-256 отримано через HTTPS;
  контрольну суму перевірено перед запуском.
- Призначення: тимчасовий JDK для Maven build і запуску Spring Boot.
- Застереження: тимчасовий каталог не є постійним налаштуванням системної Java.
