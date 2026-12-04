# Доповнення до технічного завдання Medical Center: джерела документації та архітектурні вимоги

Під час розробки інформаційної системи Medical Center необхідно використовувати наведені нижче джерела технічної документації, навчальні матеріали та архітектурні рекомендації.

## 1. Обов'язкові матеріали для опрацювання

1. Spring Web Services Reference Documentation:
https://docs.spring.io/spring-ws/docs/current/reference/html/

2. OpenJDK HTTP Client:
https://openjdk.org/groups/net/httpclient/

3. Getting Started with Java:
https://dev.java/learn/first-steps/first-java-code/getting-started/

4. The Java Language Specification, Java SE 27 Edition:
https://docs.oracle.com/en/java/javase/27/docs/specs/jls/index.html

5. Java SE 27 API Specification:
https://docs.oracle.com/en/java/javase/27/docs/api/index.html

6. Навчальний відеоматеріал:
https://www.youtube.com/watch?v=XnhTJmKjGSQ&t=174s

7. MIT. Java Web Applications — Architecture and Practices:
https://wikis.mit.edu/confluence/display/CSF/Java+Web+Applications+-+Architecture+and+Practices

8. Info Planet. Anatomy of a Java Web App:
https://www.infoplanet.in/learn/advanced-java/java-web-app-structure/

9. Oracle. Web Application Structure:
https://docs.oracle.com/cd/E19146-01/821-0790/abxft/index.html

10. Info Planet. Deploying a Java Web App:
https://www.infoplanet.in/learn/advanced-java/deploy-java-web-app/

Опрацюй доступні джерела та визнач їхнє практичне застосування в проєкті.

Не стверджуй, що матеріал опрацьовано повністю, якщо доступний лише заголовок, пошуковий фрагмент або метадані. Для недоступних матеріалів зафіксуй обмеження.

## 2. Правила використання документації

Java Language Specification та Java SE API Specification використовуй як основні джерела щодо синтаксису, системи типів, класів, інтерфейсів та стандартних бібліотек Java 27.

Дотримуйся стандартних правил іменування Java-класів, методів, пакетів та констант.

Застосовуй типи LocalDate, LocalTime, Instant та BigDecimal відповідно до погодженої фізичної моделі PostgreSQL.

Не використовуй preview-функції Java 27 без окремого обґрунтування.

## 3. Архітектурні принципи MIT

Адаптуй багаторівневу архітектуру, описану в матеріалі MIT, до затвердженого стеку.

Забезпеч:

- відокремлення рівня представлення від бізнес-логіки;
- відокремлення бізнес-логіки від механізмів доступу до даних;
- використання спільного сервісного шару компонентами Vaadin і REST;
- відсутність бізнес-логіки в контролерах та репозиторіях;
- керування транзакціями на сервісному рівні;
- використання Spring Dependency Injection;
- відсутність змінюваного стану користувача в singleton-сервісах;
- відповідність Java-сутностей погодженій фізичній схемі БД.

Не копіюй застарілі архітектурні компоненти Java 6, JSP або Oracle Database, якщо вони суперечать затвердженому технологічному стеку.

## 4. REST API та Spring Web Services

Не ототожнюй Spring Web Services зі Spring MVC.

Основний програмний інтерфейс Medical Center — REST API, який реалізовуватиметься через Spring MVC.

Використовуй:

https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller.html

Spring-WS розглядай як додаткове джерело щодо SOAP-вебсервісів, XML та контрактного підходу до інтеграції.

Не додавай Spring-WS або SOAP API без окремого погодження.

## 5. Java HTTP Client

На майбутньому етапі тестування REST API допускається використання стандартного java.net.http.HttpClient.

Передбач можливість перевірки:

- HTTP GET;
- HTTP POST;
- HTTP PUT;
- HTTP DELETE;
- кодів відповідей;
- автентифікації та авторизації;
- структури JSON-відповідей.

Не створюй HTTP-виклики з Vaadin-компонентів до REST API того самого застосунку.

Не додавай зовнішніх HTTP-клієнтських залежностей без обґрунтування.

## 6. Структура та розгортання

Дотримуйся стандартної структури Maven:

https://maven.apache.org/guides/introduction/introduction-to-the-standard-directory-layout.html

Використовуй Spring Boot executable JAR та вбудований вебсервер.

Не переходь на WAR, JSP, ручне налаштування web.xml або зовнішній сервер застосунків без окремої необхідності.

Фінальне розгортання здійснюватиметься через Docker Compose із двома контейнерами: вебзастосунок і PostgreSQL.

## 7. Документація джерел

Створи файл:

docs/references.md

Для кожного джерела зазнач:

- назву;
- автора або організацію;
- URL;
- версію документації або дату публікації, якщо доступні;
- дату звернення;
- статус доступності;
- призначення;
- компоненти проєкту, для яких джерело використовувалося;
- застереження щодо застарілості матеріалу.

Окремо класифікуй джерела:

1. Офіційні специфікації.
2. Документація технологій.
3. Архітектурні матеріали.
4. Навчальні статті.
5. Відеоматеріали.

Додай посилання на docs/references.md до README.md та AGENTS.md.

Не видаляй раніше затверджених вимог.

## 8. Пріоритетність вимог

У разі суперечностей між навчальними матеріалами та сучасною документацією використовуй такий порядок пріоритетності:

1. Погоджене технічне завдання Medical Center.
2. Погоджена ER-модель та SQL-міграції.
3. Офіційні специфікації й документація фактично використовуваних версій технологій.
4. Архітектурні рекомендації.
5. Навчальні матеріали.

Суперечності документуй, а не виправляй шляхом самовільної зміни архітектури.

Після підготовки документації продовжуй виконання завдання № 02. Не розширюй межі поточного етапу та не переходь до Hibernate-сутностей, REST API або UI без завершення перевірки PostgreSQL.