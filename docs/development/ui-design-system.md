# Aura у Medical Center

Еталонні представлення завдання 15.3 використовують світлий preset Aura з Vaadin 25.3.7. Єдиний `MedicalCenterShell` підключає `Aura.STYLESHEET` та `medical-center.css`. Локальний CSS задає компонування, адаптивні розміри, межі й оформлення власних панелей через змінні Aura та Vaadin. Компоненти входу, навігації, таблиць, меню й форм використовують стилі Aura.

| Представлення | Композиція |
| --- | --- |
| Вхід | Медичний символ, назва системи й локалізована форма LoginForm |
| Кабінет адміністратора | AppLayout, SideNav, DrawerToggle, Scroller, Avatar, фактичні показники StatisticsService і три робочі переходи |
| Пацієнти | Заголовок з основною дією, окремі фільтри, Grid, закріплена колонка MenuBar і серверна пагінація |
| Форма пацієнта | FormLayout із двома групами полів, Binder, адаптивні колонки й стандартний footer Dialog |

Форма відкривається в Dialog на всіх розмірах. Це дозволяє використати ту саму форму створення й редагування зі збереженням контексту списку. Початковий порядок колонок і ширини залишають ПІБ ближче до початку таблиці, а операції доступні в закріпленій колонці. Другорядні значення доступні в деталях. Відображення використовує `uk-UA` і `Europe/Kyiv`.

## Джерела

- [Aura](https://vaadin.com/docs/latest/styling/themes/aura), [колір](https://vaadin.com/docs/latest/styling/themes/aura/color), [типографіка](https://vaadin.com/docs/latest/styling/themes/aura/typography), [AppLayout](https://vaadin.com/docs/latest/styling/themes/aura/app-layout), [загальні властивості](https://vaadin.com/docs/latest/styling/themes/aura/other), [компоненти](https://vaadin.com/docs/latest/components) та [редактор](https://vaadin.github.io/web-components/aura.html). Назви властивостей перевірено також у `aura.css` фактичної Maven-залежності.
- [Form example v25](https://github.com/vaadin/vaadin-form-example/tree/v25). У `MainView` переглянуто групування, ResponsiveStep, BeanValidationBinder і Notification. Еталонна форма використовує Binder із локальними повідомленнями, а сервіс продовжує валідувати PatientInput.
- [REST example v25](https://github.com/vaadin/vaadin-rest-example/tree/v25). Переглянуто `MainLayout`, `AppShell` і callback у `LazyDTOView`. Medical Center зберігає чинну посторінкову вибірку через локальний сервіс.
- [Database example v25](https://github.com/vaadin/vaadin-database-example/tree/v25). `MainView` делегує доступ до даних `MovieService`, задає ширини колонок і використовує LitRenderer для посилання. У таблиці пацієнтів для операцій потрібен штатний MenuBar.
- [Бібліотека Aura у Figma](https://www.figma.com/community/file/1634129379077243697/aura-vaadin-design-system). Публічна сторінка була недоступна через веб-інструмент, доступну копію бібліотеки не підтверджено.

## Візуальне уточнення за двома знімками Aura

Спільна оболонка має візуально відокремлені групи навігації та компактний медичний знак. Кабінет адміністратора показує три окремі картки показників і розподіл прийомів за статусами за поточний місяць. Значення та частки походять із StatisticsService. У реєстрі пацієнтів ім’я і номер картки згруповані в одній клітинці, стан має текстовий індикатор, фільтри й пагінація входять до рамки таблиці.

- Композицію панелі показників і таблиці адаптовано з двох наданих знімків Aura.
- Групування фільтрів із Grid і збереження серверної вибірки спираються на [приклад відкладеного завантаження](https://drewharvey.github.io/vaadin-flow-spring-lazy-loading-tutorial/) та [приклади Grid](https://github.com/drewharvey/vaadin-video-examples).
- Розміщення основної дії в заголовку, використання Java-компонентів і ролева оболонка спираються на [посібник Polaris CRM](https://drewharvey.github.io/vaadin-intro-tutorial/), [його репозиторій](https://github.com/drewharvey/vaadin-intro-tutorial) і [документацію Vaadin](https://vaadin.com/docs/latest).
- [NeuroWatch](https://github.com/des-felins/neurowatch) переглянуто як окремий проєкт зі своєю предметною областю. Компонування цього оновлення визначили знімки Aura та дані Medical Center.
