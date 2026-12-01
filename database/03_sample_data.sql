-- =====================================================================
-- 03 - Sample registry data (run once, after 01 and 02)
-- Stock starts at 0 on purpose: every kilo should come from a Goods
-- Receiving transaction so the stock audit query below always balances.
-- =====================================================================

USE bananago_inventory;

INSERT INTO products (variety, product_name, unit, selling_price, current_stock) VALUES
('Lakatan',   'Lakatan Banana',   'kg', 90.00, 0),
('Latundan',  'Latundan Banana',  'kg', 75.00, 0),
('Saba',      'Saba Banana',      'kg', 55.00, 0),
('Cavendish', 'Cavendish Banana', 'kg', 80.00, 0);

INSERT INTO suppliers (supplier_name, contact_number, address) VALUES
('Mindanao Banana Growers Coop', '09171234567', 'Davao City'),
('Dela Cruz Family Farm',        '09281234567', 'Tagum City'),
('Sunrise Agri Supply',          '09391234567', 'Cagayan de Oro City');

INSERT INTO employees (employee_name, position, contact_number) VALUES
('Maria Santos',   'Inventory Clerk',  '09451112222'),
('Juan Reyes',     'Warehouse Staff',  '09453334444'),
('Ana Villanueva', 'Store Supervisor', '09455556666');

-- =====================================================================
-- Verification queries (uncomment and run one at a time)
-- =====================================================================

-- Should list 8 tables:
-- SHOW TABLES;

-- Should FAIL (supplier 99 does not exist) -> proves the foreign key works:
-- INSERT INTO receiving (supplier_id, employee_id, receiving_date) VALUES (99, 1, CURDATE());

-- Stock audit: computed_stock must equal current_stock for every product.
-- Keep this for final testing.
-- SELECT p.product_id, p.product_name, p.current_stock,
--        COALESCE(r.total, 0) - COALESCE(i.total, 0)
--          + COALESCE(a.inc, 0) - COALESCE(a.dec_, 0) AS computed_stock
-- FROM products p
-- LEFT JOIN (SELECT product_id, SUM(quantity) AS total FROM receiving_items GROUP BY product_id) r
--        ON r.product_id = p.product_id
-- LEFT JOIN (SELECT product_id, SUM(quantity) AS total FROM issuance_items GROUP BY product_id) i
--        ON i.product_id = p.product_id
-- LEFT JOIN (SELECT product_id,
--                   SUM(CASE WHEN adjustment_type = 'Increase' THEN quantity ELSE 0 END) AS inc,
--                   SUM(CASE WHEN adjustment_type = 'Decrease' THEN quantity ELSE 0 END) AS dec_
--            FROM stock_adjustments GROUP BY product_id) a
--        ON a.product_id = p.product_id;
