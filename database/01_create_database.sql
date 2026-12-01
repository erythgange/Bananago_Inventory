-- =====================================================================
-- 01 - Database + Product Registry table
-- Run this first. If you already ran the OLD version of this script
-- (without the variety column), run this once instead of re-running it:
--   ALTER TABLE bananago_inventory.products
--     ADD COLUMN variety VARCHAR(30) NOT NULL DEFAULT 'Lakatan' AFTER product_id;
-- =====================================================================

CREATE DATABASE IF NOT EXISTS bananago_inventory
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE bananago_inventory;

CREATE TABLE IF NOT EXISTS products (
    product_id INT NOT NULL AUTO_INCREMENT,
    variety VARCHAR(30) NOT NULL,                 -- Lakatan, Latundan, Saba, Cavendish
    product_name VARCHAR(100) NOT NULL,
    unit VARCHAR(20) NOT NULL DEFAULT 'kg',
    selling_price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    current_stock DECIMAL(12,3) NOT NULL DEFAULT 0.000,
    PRIMARY KEY (product_id),
    UNIQUE KEY uq_products_product_name (product_name),
    CONSTRAINT chk_products_selling_price CHECK (selling_price >= 0),
    CONSTRAINT chk_products_current_stock CHECK (current_stock >= 0)
) ENGINE=InnoDB;
