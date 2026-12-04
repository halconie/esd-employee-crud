-- =====================================================================
-- insert_data.sql
-- Master data: departments and their capacities.
-- Legal is deliberately small (2) to demonstrate the "department full" rule.
-- Employees are not seeded: each needs a photograph, so they are
-- registered through the application.
-- =====================================================================

INSERT INTO departments (name, capacity) VALUES
    ('Engineering',     10),
    ('Finance',          5),
    ('Human Resources',  4),
    ('Sales',            8),
    ('Legal',            2)
ON CONFLICT (name) DO NOTHING;
