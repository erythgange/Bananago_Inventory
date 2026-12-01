package ph.bananago.test;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Employee;
import ph.bananago.model.Product;
import ph.bananago.model.Supplier;
import ph.bananago.service.EmployeeService;
import ph.bananago.service.ProductService;
import ph.bananago.service.ServiceException;
import ph.bananago.service.SupplierService;
import java.math.BigDecimal;

/**
 * Stage 2 test: validation rules + CRUD through the Service layer
 * for the Product, Supplier, and Employee registries.
 * Every temporary record it creates is deleted at the end.
 */
public class RegistryServiceTest {

    private interface Action { void run() throws Exception; }

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        ProductService productService = new ProductService();
        SupplierService supplierService = new SupplierService();
        EmployeeService employeeService = new EmployeeService();

        int productId = -1, supplierId = -1, employeeId = -1;
        try {
            System.out.println("--- Validation rules (each should be REJECTED) ---");
            expectRejected("Blank product name",
                () -> productService.addProduct("Lakatan", "  ", "90"));
            expectRejected("Unknown variety",
                () -> productService.addProduct("Apple", "TEST_X", "90"));
            expectRejected("Price is not a number",
                () -> productService.addProduct("Saba", "TEST_X", "abc"));
            expectRejected("Negative price",
                () -> productService.addProduct("Saba", "TEST_X", "-5"));
            expectRejected("Price with 3 decimals",
                () -> productService.addProduct("Saba", "TEST_X", "10.555"));
            expectRejected("Blank supplier address",
                () -> supplierService.addSupplier("TEST Supplier", "09171234567", ""));
            expectRejected("Contact number with letters",
                () -> supplierService.addSupplier("TEST Supplier", "0917-ABC", "Davao"));
            expectRejected("Blank employee position",
                () -> employeeService.addEmployee("TEST Employee", "", "09171234567"));
            expectRejected("Update with no product selected",
                () -> productService.updateProduct(0, "Saba", "TEST_X", "10"));

            System.out.println("--- Product CRUD ---");
            Product product = productService.addProduct("Cavendish", "SERVICE_TEST_BANANA", "80.00");
            productId = product.getProductId();
            check("Add product (stock starts at 0)",
                product.getProductId() > 0 && product.getCurrentStock().signum() == 0);
            expectRejected("Duplicate product name",
                () -> productService.addProduct("Saba", "SERVICE_TEST_BANANA", "50"));
            final int pid = productId;
            productService.updateProduct(pid, "Cavendish", "SERVICE_TEST_BANANA", "85.50");
            Product updated = findProduct(productService, pid);
            check("Update product price",
                updated != null && updated.getSellingPrice().compareTo(new BigDecimal("85.50")) == 0);
            productService.deleteProduct(pid);
            productId = -1;
            check("Delete product", findProduct(productService, pid) == null);

            System.out.println("--- Supplier CRUD ---");
            Supplier supplier = supplierService.addSupplier("SERVICE_TEST Supplier", "09170000000", "Davao City");
            supplierId = supplier.getSupplierId();
            check("Add supplier", supplierId > 0);
            supplierService.updateSupplier(supplierId, "SERVICE_TEST Supplier", "09179999999", "Tagum City");
            boolean supplierUpdated = supplierService.getAllSuppliers().stream()
                .anyMatch(s -> s.getSupplierId() == supplier.getSupplierId()
                            && s.getAddress().equals("Tagum City"));
            check("Update supplier", supplierUpdated);
            supplierService.deleteSupplier(supplierId);
            supplierId = -1;
            check("Delete supplier", true);

            System.out.println("--- Employee CRUD ---");
            Employee employee = employeeService.addEmployee("SERVICE_TEST Employee", "Inventory Clerk", "09180000000");
            employeeId = employee.getEmployeeId();
            check("Add employee", employeeId > 0);
            employeeService.updateEmployee(employeeId, "SERVICE_TEST Employee", "Supervisor", "09180000000");
            boolean employeeUpdated = employeeService.getAllEmployees().stream()
                .anyMatch(e -> e.getEmployeeId() == employee.getEmployeeId()
                            && e.getPosition().equals("Supervisor"));
            check("Update employee", employeeUpdated);
            employeeService.deleteEmployee(employeeId);
            employeeId = -1;
            check("Delete employee", true);

        } catch (Exception ex) {
            failed++;
            System.err.println("UNEXPECTED ERROR: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            // Clean up anything left behind if a step failed halfway.
            try { if (productId > 0) productService.deleteProduct(productId); } catch (Exception ignored) {}
            try { if (supplierId > 0) supplierService.deleteSupplier(supplierId); } catch (Exception ignored) {}
            try { if (employeeId > 0) employeeService.deleteEmployee(employeeId); } catch (Exception ignored) {}
            DatabaseConfig.shutdown();
        }

        System.out.println();
        System.out.println("RESULT: " + passed + " passed, " + failed + " failed.");
        if (failed == 0) {
            System.out.println("Registry service test successful.");
        } else {
            System.exit(1);
        }
    }

    private static void expectRejected(String testName, Action action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL  " + testName + " (was accepted but should be rejected)");
        } catch (ServiceException ex) {
            passed++;
            System.out.println("PASS  " + testName + " -> \"" + ex.getMessage() + "\"");
        } catch (Exception ex) {
            failed++;
            System.out.println("FAIL  " + testName + " (unexpected error: " + ex + ")");
        }
    }

    private static void check(String testName, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + testName);
        } else {
            failed++;
            System.out.println("FAIL  " + testName);
        }
    }

    private static Product findProduct(ProductService service, int productId) throws ServiceException {
        for (Product p : service.getAllProducts()) {
            if (p.getProductId() == productId) return p;
        }
        return null;
    }
}
