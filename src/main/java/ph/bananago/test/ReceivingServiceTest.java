package ph.bananago.test;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Employee;
import ph.bananago.model.Product;
import ph.bananago.model.Receiving;
import ph.bananago.model.ReceivingItem;
import ph.bananago.model.Supplier;
import ph.bananago.service.EmployeeService;
import ph.bananago.service.ProductService;
import ph.bananago.service.ReceivingService;
import ph.bananago.service.ServiceException;
import ph.bananago.service.SupplierService;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 3 test: Goods Receiving rules, stock increase, and transaction rollback.
 * Creates temporary products/supplier/employee and removes everything at the end.
 */
public class ReceivingServiceTest {

    private interface Action { void run() throws Exception; }

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        ProductService productService = new ProductService();
        SupplierService supplierService = new SupplierService();
        EmployeeService employeeService = new EmployeeService();
        ReceivingService receivingService = new ReceivingService();

        int productA = -1, productB = -1, supplierId = -1, employeeId = -1;
        List<Integer> createdReceipts = new ArrayList<>();
        try {
            Product a = productService.addProduct("Saba", "RCV_TEST_A", "50");
            Product b = productService.addProduct("Lakatan", "RCV_TEST_B", "90");
            Supplier s = supplierService.addSupplier("RCV TEST Supplier", "09171234567", "Test City");
            Employee e = employeeService.addEmployee("RCV TEST Employee", "Tester", "09171234567");
            productA = a.getProductId();
            productB = b.getProductId();
            supplierId = s.getSupplierId();
            employeeId = e.getEmployeeId();
            final int pa = productA, pb = productB, sid = supplierId, eid = employeeId;
            LocalDate today = LocalDate.now();

            System.out.println("--- Validation rules (each should be REJECTED) ---");
            expectRejected("No supplier selected",
                () -> receivingService.receive(0, eid, today, lines(pa, "5")));
            expectRejected("No employee selected",
                () -> receivingService.receive(sid, 0, today, lines(pa, "5")));
            expectRejected("No date",
                () -> receivingService.receive(sid, eid, null, lines(pa, "5")));
            expectRejected("Future date",
                () -> receivingService.receive(sid, eid, today.plusDays(1), lines(pa, "5")));
            expectRejected("No items",
                () -> receivingService.receive(sid, eid, today, new ArrayList<>()));
            expectRejected("Quantity zero",
                () -> receivingService.receive(sid, eid, today, lines(pa, "0")));
            expectRejected("Negative quantity",
                () -> receivingService.receive(sid, eid, today, lines(pa, "-3")));
            expectRejected("Quantity with 4 decimals",
                () -> receivingService.receive(sid, eid, today, lines(pa, "1.2345")));
            expectRejected("Quantity is not a number",
                () -> ReceivingService.parseQuantity("abc"));
            expectRejected("Blank quantity",
                () -> ReceivingService.parseQuantity("  "));
            expectRejected("Same product on two lines",
                () -> receivingService.receive(sid, eid, today, lines(pa, "1", pa, "2")));

            System.out.println("--- Receiving increases stock (one receipt, many items) ---");
            Receiving r1 = receivingService.receive(sid, eid, today, lines(pa, "10.5", pb, "4"));
            createdReceipts.add(r1.getReceivingId());
            check("Receipt saved with an ID", r1.getReceivingId() > 0);
            check("Product A stock is 10.500", stockOf(productService, pa).compareTo(new BigDecimal("10.5")) == 0);
            check("Product B stock is 4.000", stockOf(productService, pb).compareTo(new BigDecimal("4")) == 0);
            check("Receipt has 2 item lines",
                receivingService.getReceivingItems(r1.getReceivingId()).size() == 2);

            Receiving r2 = receivingService.receive(sid, eid, today, lines(pa, "2"));
            createdReceipts.add(r2.getReceivingId());
            check("Second receipt adds on top: A = 12.500",
                stockOf(productService, pa).compareTo(new BigDecimal("12.5")) == 0);
            check("Receipt list contains both receipts", receivingService.getAllReceivings().stream()
                .filter(r -> createdReceipts.contains(r.getReceivingId())).count() == 2);

            System.out.println("--- Rollback: one bad line must save NOTHING ---");
            int receiptsBefore = receivingService.getAllReceivings().size();
            expectRejected("Receipt with a non-existent product",
                () -> receivingService.receive(sid, eid, today, lines(pa, "5", 999999, "1")));
            check("Receipt count unchanged after failure",
                receivingService.getAllReceivings().size() == receiptsBefore);
            check("Product A stock unchanged after failure (still 12.500)",
                stockOf(productService, pa).compareTo(new BigDecimal("12.5")) == 0);

        } catch (Exception ex) {
            failed++;
            System.out.println("UNEXPECTED ERROR: " + ex);
            ex.printStackTrace();
        } finally {
            System.out.println("--- Cleanup ---");
            cleanup(createdReceipts, productService, supplierService, employeeService,
                    productA, productB, supplierId, employeeId);
            System.out.println("\nPassed: " + passed + "   Failed: " + failed);
            DatabaseConfig.shutdown();
        }
    }

    /** Builds item lines from (productId, quantityText) pairs. Quantity text is parsed exactly like the UI does. */
    private static List<ReceivingItem> lines(Object... pairs) throws ServiceException {
        List<ReceivingItem> items = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            int productId = (Integer) pairs[i];
            String quantityText = (String) pairs[i + 1];
            // 4-decimal / zero / negative values are meant to reach receive() and be rejected there
            BigDecimal quantity = new BigDecimal(quantityText);
            items.add(new ReceivingItem(productId, null, quantity));
        }
        return items;
    }

    private static BigDecimal stockOf(ProductService productService, int productId) throws ServiceException {
        for (Product p : productService.getAllProducts()) {
            if (p.getProductId() == productId) {
                return p.getCurrentStock();
            }
        }
        throw new ServiceException("Test product disappeared: " + productId);
    }

    private static void cleanup(List<Integer> receipts, ProductService productService,
                                SupplierService supplierService, EmployeeService employeeService,
                                int productA, int productB, int supplierId, int employeeId) {
        try (Connection c = DatabaseConfig.getDataSource().getConnection()) {
            for (int id : receipts) {   // receiving_items are removed by ON DELETE CASCADE
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM receiving WHERE receiving_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            }
        } catch (Exception ex) {
            System.out.println("Cleanup of receipts failed: " + ex);
        }
        try { if (productA > 0) productService.deleteProduct(productA); } catch (Exception ex) { System.out.println("Cleanup A: " + ex.getMessage()); }
        try { if (productB > 0) productService.deleteProduct(productB); } catch (Exception ex) { System.out.println("Cleanup B: " + ex.getMessage()); }
        try { if (supplierId > 0) supplierService.deleteSupplier(supplierId); } catch (Exception ex) { System.out.println("Cleanup supplier: " + ex.getMessage()); }
        try { if (employeeId > 0) employeeService.deleteEmployee(employeeId); } catch (Exception ex) { System.out.println("Cleanup employee: " + ex.getMessage()); }
    }

    private static void check(String label, boolean ok) {
        if (ok) { passed++; System.out.println("PASS  " + label); }
        else    { failed++; System.out.println("FAIL  " + label); }
    }

    private static void expectRejected(String label, Action action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL  " + label + " (was accepted but should be rejected)");
        } catch (ServiceException ex) {
            passed++;
            System.out.println("PASS  " + label + "  ->  " + ex.getMessage());
        } catch (Exception ex) {
            failed++;
            System.out.println("FAIL  " + label + " (wrong exception: " + ex + ")");
        }
    }
}
