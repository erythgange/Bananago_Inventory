package ph.bananago.test;

import ph.bananago.dao.ProductDAO;
import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Product;
import java.math.BigDecimal;

public class ProductDaoTest {
    public static void main(String[] args) {
        ProductDAO dao = new ProductDAO();
        int testId = -1;
        try {
            Product testProduct = new Product(
                "Lakatan",
                "DAO_TEST_BANANA",
                "kg",
                new BigDecimal("99.50"),
                new BigDecimal("12.000")
            );

            testId = dao.insert(testProduct);
            System.out.println("INSERT passed. New ID: " + testId);

            Product loaded = dao.findById(testId);
            if (loaded == null || !"DAO_TEST_BANANA".equals(loaded.getProductName())
                    || !"Lakatan".equals(loaded.getVariety())) {
                throw new IllegalStateException("READ by ID failed.");
            }
            System.out.println("READ by ID passed: " + loaded);

            // Try to change price AND stock. Only the price should change.
            loaded.setSellingPrice(new BigDecimal("105.00"));
            loaded.setCurrentStock(new BigDecimal("999.000"));
            if (!dao.update(loaded)) throw new IllegalStateException("UPDATE failed.");
            Product afterUpdate = dao.findById(testId);
            if (afterUpdate.getSellingPrice().compareTo(new BigDecimal("105.00")) != 0) {
                throw new IllegalStateException("UPDATE did not save the new price.");
            }
            if (afterUpdate.getCurrentStock().compareTo(new BigDecimal("12.000")) != 0) {
                throw new IllegalStateException("UPDATE changed current_stock; registry edits must not touch stock.");
            }
            System.out.println("UPDATE passed (price changed, stock unchanged).");

            System.out.println("READ ALL returned " + dao.findAll().size() + " product(s).");

            if (!dao.delete(testId)) throw new IllegalStateException("DELETE failed.");
            testId = -1;
            System.out.println("DELETE passed. ProductDAO CRUD test successful.");
        } catch (Exception ex) {
            System.err.println("ProductDAO test failed: " + ex.getMessage());
            ex.printStackTrace();
            if (testId > 0) {
                try { dao.delete(testId); } catch (Exception cleanup) {
                    System.err.println("Could not clean up test row: " + cleanup.getMessage());
                }
            }
            System.exit(1);
        } finally {
            DatabaseConfig.shutdown();
        }
    }
}
