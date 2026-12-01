-- =====================================================================
-- 02 - Supplier/Employee registries + the three inventory sub-modules
-- Run after 01_create_database.sql.
-- Quantities use DECIMAL(12,3) to match products.current_stock (kg).
-- =====================================================================

USE bananago_inventory;

-- ---------------- Registries ----------------

CREATE TABLE IF NOT EXISTS suppliers (
    supplier_id INT NOT NULL AUTO_INCREMENT,
    supplier_name VARCHAR(100) NOT NULL,
    contact_number VARCHAR(20) NOT NULL,
    address VARCHAR(255) NOT NULL,
    PRIMARY KEY (supplier_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS employees (
    employee_id INT NOT NULL AUTO_INCREMENT,
    employee_name VARCHAR(100) NOT NULL,
    position VARCHAR(50) NOT NULL,
    contact_number VARCHAR(20) NOT NULL,
    PRIMARY KEY (employee_id)
) ENGINE=InnoDB;

-- ---------------- Goods Receiving (one-to-many) ----------------

CREATE TABLE IF NOT EXISTS receiving (
    receiving_id INT NOT NULL AUTO_INCREMENT,
    supplier_id INT NOT NULL,
    employee_id INT NOT NULL,
    receiving_date DATE NOT NULL,
    PRIMARY KEY (receiving_id),
    CONSTRAINT fk_receiving_supplier FOREIGN KEY (supplier_id)
        REFERENCES suppliers (supplier_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_receiving_employee FOREIGN KEY (employee_id)
        REFERENCES employees (employee_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS receiving_items (
    receiving_item_id INT NOT NULL AUTO_INCREMENT,
    receiving_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    PRIMARY KEY (receiving_item_id),
    CONSTRAINT chk_receiving_items_quantity CHECK (quantity > 0),
    CONSTRAINT fk_receiving_items_receiving FOREIGN KEY (receiving_id)
        REFERENCES receiving (receiving_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_receiving_items_product FOREIGN KEY (product_id)
        REFERENCES products (product_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ---------------- Stock Issuance (one-to-many) ----------------

CREATE TABLE IF NOT EXISTS issuance (
    issuance_id INT NOT NULL AUTO_INCREMENT,
    order_reference VARCHAR(30) NOT NULL,          -- simple Bananago order ref, e.g. BGO-0001
    employee_id INT NOT NULL,
    issuance_date DATE NOT NULL,
    PRIMARY KEY (issuance_id),
    CONSTRAINT fk_issuance_employee FOREIGN KEY (employee_id)
        REFERENCES employees (employee_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS issuance_items (
    issuance_item_id INT NOT NULL AUTO_INCREMENT,
    issuance_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    PRIMARY KEY (issuance_item_id),
    CONSTRAINT chk_issuance_items_quantity CHECK (quantity > 0),
    CONSTRAINT fk_issuance_items_issuance FOREIGN KEY (issuance_id)
        REFERENCES issuance (issuance_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_issuance_items_product FOREIGN KEY (product_id)
        REFERENCES products (product_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ---------------- Stock Adjustment ----------------

CREATE TABLE IF NOT EXISTS stock_adjustments (
    adjustment_id INT NOT NULL AUTO_INCREMENT,
    product_id INT NOT NULL,
    employee_id INT NOT NULL,
    adjustment_type ENUM('Increase', 'Decrease') NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    reason VARCHAR(255) NOT NULL,                  -- Spoiled, Damaged, Missing, Recount...
    adjustment_date DATE NOT NULL,
    PRIMARY KEY (adjustment_id),
    CONSTRAINT chk_stock_adjustments_quantity CHECK (quantity > 0),
    CONSTRAINT chk_stock_adjustments_reason CHECK (CHAR_LENGTH(TRIM(reason)) > 0),
    CONSTRAINT fk_stock_adjustments_product FOREIGN KEY (product_id)
        REFERENCES products (product_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_stock_adjustments_employee FOREIGN KEY (employee_id)
        REFERENCES employees (employee_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;
