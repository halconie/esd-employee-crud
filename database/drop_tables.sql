-- =====================================================================
-- drop_tables.sql
-- Resets the schema (reverse dependency order). Development use only.
-- =====================================================================
DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS departments;
DROP SEQUENCE IF EXISTS employee_id_seq;
