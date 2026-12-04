# Надані матеріали та застосування

Перевірено 2026-12-02. Вимоги користувача мають пріоритет над загальними прикладами.

| Джерело | Статус і застосування |
|---|---|
| [Spring Web Services](https://docs.spring.io/spring-ws/docs/current/reference/html/) | Доступне. Описує SOAP/XML та contract-first підхід. SOAP не додано: погоджено REST, який буде реалізовано пізніше. |
| [OpenJDK HTTP Client](https://openjdk.org/groups/net/httpclient/) | Отримано через curl після помилки браузерного читання. Стандартний java.net.http; підстав додавати внутрішні HTTP-виклики з Vaadin немає. |
| [Getting Started with Java](https://dev.java/learn/first-steps/first-java-code/getting-started/) | Доступне. Розмежовано JDK, компіляцію й виконання; перевірено java та javac. |
| [Java 27 JLS](https://docs.oracle.com/en/java/javase/27/docs/specs/jls/index.html) | Доступний індекс специфікації Java 27. Рівень компіляції залишено 27; локально встановлено лише 26.0.2. |
| [Java 27 API](https://docs.oracle.com/en/java/javase/27/docs/api/index.html) | Доступний індекс API. Типи Instant/LocalDate/LocalTime/BigDecimal для майбутніх mappings зафіксовано у вимогах; entities поки не створені. |
| [Flyway tutorial — CyberJAR](https://www.youtube.com/watch?v=XnhTJmKjGSQ&t=174s) | Метадані oEmbed та HTML отримано. Назва: Flyway in Spring Boot: Step-by-Step tutorial with Maven (Beginner Friendly). Повний зміст відео/субтитрів не підтверджено; не заявляємо перегляду. |
| [MIT: Architecture and Practices](https://wikis.mit.edu/confluence/display/CSF/Java+Web+Applications+-+Architecture+and+Practices) | Сторінка доступна, матеріал 2012 року. Розглянуто як історичний контекст; актуальні версії визначає затверджений стек. |
| [Info Planet: structure](https://www.infoplanet.in/learn/advanced-java/java-web-app-structure/) | Доступне. Узгоджується зі структурою main/test/resources і поділом шарів у завданні. Технічні рішення спираються також на офіційні джерела. |
| [Oracle: Web Application Structure](https://docs.oracle.com/cd/E19146-01/821-0790/abxft/index.html) | Доступне. Історична структура WAR/WEB-INF; не переноситься механічно на погоджений executable JAR. |
| [Info Planet: deployment](https://www.infoplanet.in/learn/advanced-java/deploy-java-web-app/) | Отримано через curl. Розглянуто JAR, профілі та зовнішню конфігурацію. Приклад Java 21 не змінює затверджену Java 27. Dockerfile застосунку відкладено згідно з вимогами. |

## Додаткові першоджерела перевірки сумісності

- [Spring Boot requirements](https://docs.spring.io/spring-boot/system-requirements.html): Boot 4.2.0 підтримує Java 27.
- [Vaadin compatibility](https://vaadin.com/docs/latest/compatibility): Vaadin 25.3 — Java 21+, Boot 4.1+.
- [Vaadin BOM metadata](https://repo.maven.apache.org/maven2/com/vaadin/vaadin-bom/maven-metadata.xml): 25.3.7 присутня; prerelease 25.4 не обрано.
- [Boot parent 4.2.0](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-parent/4.2.0/spring-boot-starter-parent-4.2.0.pom): завантажено фактичний POM.
- [Apache Maven Wrapper](https://github.com/apache/maven-wrapper/tree/maven-wrapper-3.3.4): офіційні скрипти 3.3.4; executable Wrapper підтверджено командою -version.

Доступність документації не дорівнює локально успішному build або runtime validation.
