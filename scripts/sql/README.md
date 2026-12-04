# SQL-сценарії

- `verify_schema.sql` — read-only перевірка каталогу та Flyway.
- `verify_constraints.sql` — поведінкові перевірки з ROLLBACK; запускайте лише в ізольованій навчальній БД.
- `report_queries.sql` — інформаційно-пошукові запити Q01–Q10.
- `demo_data_corrected.sql` — синтетичний набір без фіксованих облікових даних; запускайте лише через `python3 scripts/init-training.py demo --project <назва> --confirm-empty-training-db` на порожній навчальній БД після Flyway.

Оригінальний `demo_data.sql` збережено лише локально і виключено з Git через опублікований навчальний пароль. Історичний файл контрольних сум `docs/database/sql-checksums.sha256` не змінено. У свіжому клоні використовуйте `docs/database/published-sql-checksums.sha256`; повна історична перевірка потребує окремої оригінальної локальної копії. Підготовка, межі та фактичні результати: [deployment-guide.md](../../docs/development/deployment-guide.md) і [database-verification.md](../../docs/database/database-verification.md).
