#!/usr/bin/env python3
"""Initialize an explicitly selected local Compose database without fixed passwords."""
import argparse
import getpass
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]

def main():
    parser = argparse.ArgumentParser(description="Ініціалізація лише обраної локальної навчальної БД після Flyway")
    parser.add_argument("mode", choices=("first-admin", "demo"))
    parser.add_argument("--project", required=True, help="Ім'я окремого Compose-проєкту")
    parser.add_argument("--confirm-empty-training-db", action="store_true", required=True)
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z0-9][a-z0-9_-]*", args.project):
        parser.error("Некоректне ім'я Compose-проєкту")
    if not sys.stdin.isatty():
        sys.exit("Для безпечного введення пароля потрібен інтерактивний термінал")
    login = None
    if args.mode == "first-admin":
        login = input("Логін першого адміністратора (a-z, 0-9, ._-): ").strip()
        if not re.fullmatch(r"[a-z0-9._-]{3,50}", login):
            parser.error("Некоректний логін")
    password = getpass.getpass("Новий пароль: ")
    confirmation = getpass.getpass("Повторіть пароль: ")
    if password != confirmation or len(password) < 15 or len(password.encode("utf-8")) > 72 or any(c in password for c in "\r\n\0"):
        sys.exit("Паролі не збігаються або не відповідають вимогам довжини")
    result = subprocess.run(["htpasswd", "-niBC", "12", "bootstrap"], input=password + "\n", text=True, capture_output=True, check=True)
    del password, confirmation
    encoded = result.stdout.strip().split(":", 1)[1]
    if not re.fullmatch(r"\$2[aby]\$12\$[./A-Za-z0-9]{53}", encoded):
        sys.exit("Не вдалося створити BCrypt-хеш")
    hashed = "{bcrypt}" + encoded
    if args.mode == "demo":
        sql = "\\set demo_password_hash '" + hashed + "'\n" + (ROOT / "scripts/sql/demo_data_corrected.sql").read_text()
    else:
        sql = """BEGIN;
SELECT pg_advisory_xact_lock(1450101);
DO $$ BEGIN
 IF (SELECT count(*) FROM flyway_schema_history WHERE success AND version IN ('1','2','3','4','5')) <> 5 THEN RAISE EXCEPTION 'Flyway V1–V5 required'; END IF;
 IF EXISTS (SELECT 1 FROM users) THEN RAISE EXCEPTION 'Users table must be empty'; END IF;
END $$;
INSERT INTO users(username,password_hash,role_id)
SELECT '%s','%s',id FROM roles WHERE name='ADMIN';
DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM users WHERE username='%s') THEN RAISE EXCEPTION 'ADMIN role missing'; END IF; END $$;
COMMIT;
""" % (login, hashed, login)
    command = ["docker", "compose", "-p", args.project, "exec", "-T", "db", "sh", "-c", 'exec psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"']
    result = subprocess.run(command, cwd=ROOT, input=sql, text=True, capture_output=True)
    if result.returncode:
        sys.exit("Ініціалізація не виконана; перевірте вибрану базу, Flyway та порожність таблиць.")
    print("Ініціалізацію завершено. Пароль і хеш не виводяться.")

if __name__ == "__main__":
    main()
