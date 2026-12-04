-- Medical Center | V5: fixed roles and initial specialty dictionary.
-- No passwords, patient records or real personal data in core migrations.
INSERT INTO roles(name, description) VALUES
    ('ADMIN', 'Адміністратор'),
    ('RECEPTIONIST', 'Реєстратор'),
    ('DOCTOR', 'Лікар');

INSERT INTO specialties(name, description) VALUES
    ('Терапія', 'Амбулаторні консультації терапевта'),
    ('Кардіологія', 'Захворювання серцево-судинної системи'),
    ('Неврологія', 'Захворювання нервової системи'),
    ('Дерматологія', 'Захворювання шкіри'),
    ('Ендокринологія', 'Захворювання ендокринної системи'),
    ('Офтальмологія', 'Захворювання органів зору'),
    ('Отоларингологія', 'Захворювання вуха, горла та носа');
