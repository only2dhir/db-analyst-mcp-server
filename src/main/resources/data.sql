INSERT INTO analytics.departments (name, location)
VALUES ('Engineering', 'Bengaluru'),
       ('Finance', 'London'),
       ('Research', 'Toronto')
ON CONFLICT (name) DO NOTHING;

INSERT INTO analytics.employees (name, joining_date, department_id)
SELECT seed.name, seed.joining_date, department.id
FROM (VALUES ('Asha Rao', DATE '2022-04-11', 'Engineering'),
             ('Diego Costa', DATE '2023-07-03', 'Engineering'),
             ('Maya Chen', DATE '2021-10-18', 'Finance'))
    AS seed(name, joining_date, department_name)
JOIN analytics.departments AS department ON department.name = seed.department_name
ON CONFLICT (department_id, name, joining_date) DO NOTHING;

INSERT INTO analytics.projects (name, budget, start_date, end_date, department_id)
SELECT seed.name, seed.budget, seed.start_date, seed.end_date, department.id
FROM (VALUES ('Reporting Platform', 95000.00, DATE '2026-01-05', NULL, 'Engineering'),
             ('Data Quality', 45000.00, DATE '2026-04-13', DATE '2026-10-30', 'Engineering'),
             ('Budget Review', 12000.00, DATE '2025-01-06', DATE '2025-03-28', 'Finance'))
    AS seed(name, budget, start_date, end_date, department_name)
JOIN analytics.departments AS department ON department.name = seed.department_name
ON CONFLICT (department_id, name) DO NOTHING;
