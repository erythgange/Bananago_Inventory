package ph.bananago.test;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Employee;
import ph.bananago.model.IssuanceItem;
import ph.bananago.model.Product;
import ph.bananago.model.ReceivingItem;
import ph.bananago.model.StockAdjustment;
import ph.bananago.model.Supplier;
import ph.bananago.service.EmployeeService;
import ph.bananago.service.IssuanceService;
import ph.bananago.service.ProductService;
import ph.bananago.service.ReceivingService;
import ph.bananago.service.ServiceException;
import ph.bananago.service.StockAdjustmentService;
import ph.bananago.service.SupplierService;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 4 test: Issuance + Adjustment rules, and the whole stock flow
 * receive -> issue -> adjust, finishing with the stock audit
 * (current_stock must equal received - issued + increases - decreases).
 * Creates temporary registry records and removes everything at the end.
 */
public class StockFlowTest {

    private interface Action { void run() throws Exception; }

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        ProductService productService = new ProductService();
        SupplierService supplierService = new SupplierService();
        EmployeeService employeeService = new EmployeeService();
        ReceivingService receivingService = new ReceivingService();
        IssuanceService issuanceService = new IssuanceService();
        StockAdjustmentService adjustmentService = new StockAdjustmentService();

        int productA = -1, productB = -1, supplierId = -1, employeeId = -1;
        try {
            Product a = productService.addProduct("Saba", "FLOW_TEST_A", "50");
            Product b = productService.addProduct("Lakatan", "FLOW_TEST_B", "90");
            Supplier s = supplierService.addSupplier("FLOW TEST Supplier", "09171234567", "Test City");
            Employee e = employeeService.addEmployee("FLOW TEST Employee", "Tester", "09171234567");
            productA = a.getProductId();
            productB = b.getProductId();
            supplierId = s.getSupplierId();
            employeeId = e.getEmployeeId();
            final int pa = productA, pb = productB, sid = supplierId, eid = employeeId;
            LocalDate today = LocalDate.now();

            // Start: A = 100 kg, B = 20 kg (through a real receipt)
            List<ReceivingItem> start = new ArrayList<>();
            start.add(new ReceivingItem(pa, null, new BigDecimal("100")));
            start.add(new ReceivingItem(pb, null, new BigDecimal("20")));
            receivingService.receive(sid, eid, today, start);
            check("Start: A = 100.000", stockOf(productService, pa).compareTo(new BigDecimal("100")) == 0);
            check("Start: B = 20.000", stockOf(productService, pb).compareTo(new BigDecimal("20")) == 0);

            System.out.println("--- Issuance validation (each should be REJECTED) ---");
            expectRejected("No order reference",
                () -> issuanceService.issue("  ", eid, today, issueLines(pa, "5")));
            expectRejected("Order reference over 30 characters",
                () -> issuanceService.issue("123456789012345678901234567890X", eid, today, issueLines(pa, "5")));
            expectRejected("No employee selected",
                () -> issuanceService.issue("BGO-T1", 0, today, issueLines(pa, "5")));
            expectRejected("No date",
                () -> issuanceService.issue("BGO-T1", eid, null, issueLines(pa, "5")));
            expectRejected("Future date",
                () -> issuanceService.issue("BGO-T1", eid, today.plusDays(1), issueLines(pa, "5")));
            expectRejected("No items",
                () -> issuanceService.issue("BGO-T1", eid, today, new ArrayList<>()));
            expectRejected("Quantity zero",
                () -> issuanceService.issue("BGO-T1", eid, today, issueLines(pa, "0")));
            expectRejected("Negative quantity",
                () -> issuanceService.issue("BGO-T1", eid, today, issueLines(pa, "-2")));
            expectRejected("Same product on two lines",
                () -> issuanceService.issue("BGO-T1", eid, today, issueLines(pa, "1", pa, "2")));
            expectRejected("Quantity is not a number",
                () -> IssuanceService.parseQuantity("abc"));

            System.out.println("--- Issuance decreases stock ---");
            String ref = "FLOWTEST-" + System.currentTimeMillis();
            issuanceService.issue(ref, eid, today, issueLines(pa, "30.5", pb, "5"));
            check("A = 69.500 after issuing 30.5", stockOf(productService, pa).compareTo(new BigDecimal("69.5")) == 0);
            check("B = 15.000 after issuing 5", stockOf(productService, pb).compareTo(new BigDecimal("15")) == 0);

            System.out.println("--- Issuance must not exceed available stock ---");
            expectRejected("Issue more than available (A has 69.5, ask 70)",
                () -> issuanceService.issue(ref + "-X", eid, today, issueLines(pa, "70")));
            check("Issuing exactly all remaining stock is allowed", tryIssue(issuanceService, ref + "-ALL", eid, today, pb, "15"));
            check("B = 0.000", stockOf(productService, pb).compareTo(BigDecimal.ZERO) == 0);

            System.out.println("--- Rollback: one bad line must save NOTHING ---");
            int issuancesBefore = issuanceService.getAllIssuances().size();
            expectRejected("Line 1 fine, line 2 too big",
                () -> issuanceService.issue(ref + "-R", eid, today, issueLines(pa, "10", pb, "1")));
            check("Issuance count unchanged after failure", issuanceService.getAllIssuances().size() == issuancesBefore);
            check("A unchanged after failure (still 69.500)", stockOf(productService, pa).compareTo(new BigDecimal("69.5")) == 0);

            System.out.println("--- Adjustment validation (each should be REJECTED) ---");
            expectRejected("No product",
                () -> adjustmentService.adjust(0, eid, StockAdjustment.DECREASE, "1", "Spoiled", today));
            expectRejected("No employee",
                () -> adjustmentService.adjust(pa, 0, StockAdjustment.DECREASE, "1", "Spoiled", today));
            expectRejected("No type chosen",
                () -> adjustmentService.adjust(pa, eid, null, "1", "Spoiled", today));
            expectRejected("Unknown type",
                () -> adjustmentService.adjust(pa, eid, "Remove", "1", "Spoiled", today));
            expectRejected("Quantity zero",
                () -> adjustmentService.adjust(pa, eid, StockAdjustment.DECREASE, "0", "Spoiled", today));
            expectRejected("Quantity not a number",
                () -> adjustmentService.adjust(pa, eid, StockAdjustment.INCREASE, "abc", "Recount", today));
            expectRejected("Reason is blank",
                () -> adjustmentService.adjust(pa, eid, StockAdjustment.DECREASE, "1", "   ", today));
            expectRejected("Future date",
                () -> adjustmentService.adjust(pa, eid, StockAdjustment.DECREASE, "1", "Spoiled", today.plusDays(1)));

            System.out.println("--- Adjustment changes stock ---");
            adjustmentService.adjust(pa, eid, StockAdjustment.DECREASE, "9.5", "Spoiled in storage", today);
            check("A = 60.000 after decrease of 9.5", stockOf(productService, pa).compareTo(new BigDecimal("60")) == 0);
            adjustmentService.adjust(pa, eid, StockAdjustment.INCREASE, "2.25", "Recount found extra", today);
            check("A = 62.250 after increase of 2.25", stockOf(productService, pa).compareTo(new BigDecimal("62.25")) == 0);

            System.out.println("--- A decrease must not take stock below 0 ---");
            expectRejected("Decrease A by 100 (has 62.25)",
                () -> adjustmentService.adjust(pa, eid, StockAdjustment.DECREASE, "100", "Too much", today));
            check("A unchanged after rejected decrease", stockOf(productService, pa).compareTo(new BigDecimal("62.25")) == 0);
            check("Adjustment list has the 2 saved adjustments for A", adjustmentService.getAllAdjustments().stream()
                .filter(x -> x.getProductId() == pa).count() == 2);

            System.out.println("--- Stock audit: current_stock = received - issued + increases - decreases ---");
            check("Audit balances for product A", auditMatches(pa));
            check("Audit balances for product B", auditMatches(pb));

        } catch (Exception ex) {
            failed++;
            System.out.println("UNEXPECTED ERROR: " + ex);
            ex.printStackTrace();
        } finally {
            System.out.println("--- Cleanup ---");
            cleanup(productService, supplierService, employeeService, productA, productB, supplierId, employeeId);
            System.out.println("\nPassed: " + passed + "   Failed: " + failed);
            DatabaseConfig.shutdown();
        }
    }

    /** Builds issuance lines from (productId, quantityText) pairs. */
    private static List<IssuanceItem> issueLines(Object... pairs) {
        List<IssuanceItem> items = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            items.add(new IssuanceItem((Integer) pairs[i], null, new BigDecimal((String) pairs[i + 1])));
        }
        return items;
    }

    private static boolean tryIssue(IssuanceService service, String ref, int employeeId, LocalDate date,
                                    int productId, String qty) {
        try {
            service.issue(ref, employeeId, date, issueLines(productId, qty));
            return true;
        } catch (ServiceException ex) {
            System.out.println("      " + ex.getMessage());
            return false;
        }
    }

    private static BigDecimal stockOf(ProductService productService, int productId) throws ServiceException {
        for (Product p : productService.getAllProducts()) {
            if (p.getProductId() == productId) {
                return p.getCurrentStock();
            }
        }
        throw new ServiceException("Test product disappeared: " + productId);
    }

    /** The audit query from 03_sample_data.sql, for one product. */
    private static boolean auditMatches(int productId) throws Exception {
        String sql = "SELECT p.current_stock, "
                   + " COALESCE((SELECT SUM(quantity) FROM receiving_items WHERE product_id = p.product_id), 0) "
                   + " - COALESCE((SELECT SUM(quantity) FROM issuance_items WHERE product_id = p.product_id), 0) "
                   + " + COALESCE((SELECT SUM(CASE WHEN adjustment_type = 'Increase' THEN quantity ELSE -quantity END) "
                   + "             FROM stock_adjustments WHERE product_id = p.product_id), 0) AS computed_stock "
                   + "FROM products p WHERE p.product_id = ?";
        try (Connection c = DatabaseConfig.getDataSource().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBigDecimal("current_stock").compareTo(rs.getBigDecimal("computed_stock")) == 0;
            }
        }
    }

    private static void cleanup(ProductService productService, SupplierService supplierService,
                                EmployeeService employeeService,
                                int productA, int productB, int supplierId, int employeeId) {
        // Transaction rows reference the test records (ON DELETE RESTRICT), so remove them first.
        try (Connection c = DatabaseConfig.getDataSource().getConnection()) {
            deleteWhere(c, "DELETE FROM issuance WHERE issuance_id IN "
                    + "(SELECT issuance_id FROM issuance_items WHERE product_id IN (?, ?))", productA, productB);
            deleteWhere(c, "DELETE FROM receiving WHERE receiving_id IN "
                    + "(SELECT receiving_id FROM receiving_items WHERE product_id IN (?, ?))", productA, productB);
            deleteWhere(c, "DELETE FROM stock_adjustments WHERE product_id IN (?, ?)", productA, productB);
        } catch (Exception ex) {
            System.out.println("Cleanup of transactions failed: " + ex);
        }
        try { if (productA > 0) productService.deleteProduct(productA); } catch (Exception ex) { System.out.println("Cleanup A: " + ex.getMessage()); }
        try { if (productB > 0) productService.deleteProduct(productB); } catch (Exception ex) { System.out.println("Cleanup B: " + ex.getMessage()); }
        try { if (supplierId > 0) supplierService.deleteSupplier(supplierId); } catch (Exception ex) { System.out.println("Cleanup supplier: " + ex.getMessage()); }
        try { if (employeeId > 0) employeeService.deleteEmployee(employeeId); } catch (Exception ex) { System.out.println("Cleanup employee: " + ex.getMessage()); }
    }

    private static void deleteWhere(Connection c, String sql, int p1, int p2) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, p1);
            ps.setInt(2, p2);
            ps.executeUpdate();
        }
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
