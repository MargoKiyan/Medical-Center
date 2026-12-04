# Завдання 06.2.1: перевірка захисту входу від CSRF

Дата: 2026-12-02.

## Причина і виправлення

Вихідний код фактично встановленого `vaadin-spring` 25.3.9 (`VaadinSecurityConfigurer.customizeCsrf`) додавав до Spring CSRF як matcher внутрішніх запитів Vaadin, так і окремий matcher налаштованого шляху login. Тому POST `/login` не перевіряв Spring CSRF-токен.

Автоматичне **налаштування** CSRF з боку `VaadinSecurityConfigurer` вимкнено через `enableCsrfConfiguration(false)`; сам Spring CSRF не вимкнено. `SecurityConfig` явно залишає виняток лише для servlet-шляху `/` за одночасної відповідності `RequestUtil.isFrameworkInternalRequest`. POST `/login` і `/api/**` не потрапляють у цей виняток навіть із параметром `v-r`. Vaadin перевіряє власний захист внутрішніх запитів; довільний heartbeat без чинного Vaadin-токена не є валідною взаємодією. Решту функцій конфігуратора, автентифікацію, захист сесії та logout збережено.

`CsrfIndexHtmlListener` використовує наданий Spring `CsrfToken` із поточного HTTP-запиту та додає на згенеровану Vaadin HTML-сторінку метатеги `_csrf_parameter` і `_csrf`. Штатний компонент `LoginForm` зчитує їх і надсилає токен як параметр форми. Генерація, зберігання, маскування й перевірка токена залишаються у Spring Security. HTML із токеном має заголовок `Cache-Control` з `no-store`, перевірений HTTP-тестом.

## Перевірки

На ізольованій PostgreSQL-базі `medical_center_entity_test` перевірено відмову POST `/login` із правильними синтетичними обліковими даними без токена, з неправильним токеном і з токеном іншої сесії; SecurityContext при цьому не автентифікований. Окремо перевірено правильний токен з правильним і неправильним паролем, неактивного користувача, всі три ролі, захист звичайного POST, заміну ідентифікатора сесії і logout. Параметри Vaadin `uidl`, `heartbeat`, `init` не обходять перевірку на `/login` та `/api/private`; внутрішній heartbeat до `/` проходить Spring-фільтри для подальшої перевірки Vaadin. Реальний HTTP-тест отримує токен із метатегів тієї самої сесії та входить із ним.

Браузерна перевірка in-app browser на локальному застосунку з ізольованою PostgreSQL: LoginView і ресурси завантажилися, помилковий пароль дав загальне повідомлення, правильний пароль відкрив HomeView, logout повернув до входу, повторний вхід завершився успішно. Циклічних перенаправлень не спостерігалося. Оскільки без валідного Spring токена вхід відхиляється, успішний вхід через саму `LoginForm` підтверджує передавання токена браузером. Синтетичний обліковий запис після перевірки видалено; основну та демонстраційну бази не змінено.

## Межі

Виняток прив'язаний до поточного кореневого servlet-шляху Vaadin. Якщо URL mapping або маршрути зміняться, matcher і тести потрібно переглянути; не розміщувати звичайні станозмінні HTTP-обробники на цьому шляху, інакше параметр, що імітує Vaadin, може обійти Spring CSRF для такого нового обробника. Захист від XSS та конфігурація довірених проксі — окремі питання; браузерна перевірка не замінює повноцінних security-тестів продуктивного розгортання.

Джерела: [Vaadin LoginForm CSRF](https://vaadin.com/docs/latest/components/login), [Vaadin Security Configurer](https://vaadin.com/docs/latest/flow/security/vaadin-security-configurer), [Spring Security CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html); вихідний код `vaadin-spring-25.3.9-sources.jar` з Maven Central.

Підсумок `./mvnw clean verify`: **282 тести виконано, 282 успішні, 0 failures, 0 errors, 0 skipped**; серед них 26 сценаріїв класу `SecurityAuthenticationPostgresTest` та 4 HTTP-сценарії `SecurityVaadinHttpPostgresTest`. Hibernate schema validation пройшла. SHA-256 міграцій V1–V5 збігаються; `git diff --check` без помилок.
