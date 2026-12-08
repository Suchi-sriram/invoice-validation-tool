-- Database setup for Invoice Validation Tool
-- Tables are auto-created by Spring Boot (ddl-auto=update) from @Entity classes

CREATE DATABASE IF NOT EXISTS invoicedb;
USE invoicedb;

-- No CREATE TABLE needed - Hibernate will auto-create:
-- 1. invoices (from Invoice.java)
-- 2. line_items (from LineItem.java)
-- 3. audit_log (from AuditLog.java)

-- For demo reset (to get IDs from 1 again):
-- SET FOREIGN_KEY_CHECKS=0;
-- TRUNCATE TABLE audit_log;
-- TRUNCATE TABLE line_items;
-- TRUNCATE TABLE invoices;
-- SET FOREIGN_KEY_CHECKS=1;
