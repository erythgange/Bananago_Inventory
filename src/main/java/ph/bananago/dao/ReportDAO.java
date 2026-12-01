package ph.bananago.dao;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.ReportTable;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.sql.DataSource;

/**
 * Read-only queries for the reports. Nothing here changes data.
 * A null "from" or "to" date means no limit on that side.
 */
public class ReportDAO {
    private final DataSource dataSource;

    public ReportDAO() {
        this(DatabaseConfig.getDataSource());
    }

    public ReportDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Goods Receiving report: one row per received item. */
    public ReportTable receiving(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT r.receiving_id, r.receiving_date, s.supplier_name, e.employee_name, "
                   + "p.product_name, p.variety, ri.quantity "
                   + "FROM receiving r "
                   + "JOIN receiving_items ri ON ri.receiving_id = r.receiving_id "
                   + "JOIN suppliers s ON s.supplier_id = r.supplier_id "
                   + "JOIN employees e ON e.employee_id = r.employee_id "
                   + "JOIN products p ON p.product_id = ri.product_id "
                   + "WHERE (? IS NULL OR r.receiving_date >= ?) AND (? IS NULL OR r.receiving_date <= ?) "
                   + "ORDER BY r.receiving_date, r.receiving_id, p.product_name";
        return run("Goods Receiving Report", sql, from, to,
                   "Receiving No.", "Date", "Supplier", "Received By", "Product", "Variety", "Quantity (kg)");
    }

    /** Stock Issuance report: one row per issued item, with its value at the current selling price. */
    public ReportTable issuance(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT i.issuance_id, i.order_reference, i.issuance_date, e.employee_name, "
                   + "p.product_name, p.variety, ii.quantity, ii.quantity * p.selling_price "
                   + "FROM issuance i "
                   + "JOIN issuance_items ii ON ii.issuance_id = i.issuance_id "
                   + "JOIN employees e ON e.employee_id = i.employee_id "
                   + "JOIN products p ON p.product_id = ii.product_id "
                   + "WHERE (? IS NULL OR i.issuance_date >= ?) AND (? IS NULL OR i.issuance_date <= ?) "
                   + "ORDER BY i.issuance_date, i.issuance_id, p.product_name";
        return run("Stock Issuance Report", sql, from, to,
                   "Issuance No.", "Order Ref.", "Date", "Issued By", "Product", "Variety",
                   "Quantity (kg)", "Value (PHP)");
    }

    /** Stock Adjustment report: one row per adjustment, with the reason. */
    public ReportTable adjustments(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT a.adjustment_id, a.adjustment_date, p.product_name, p.variety, "
                   + "a.adjustment_type, a.quantity, a.reason, e.employee_name "
                   + "FROM stock_adjustments a "
                   + "JOIN products p ON p.product_id = a.product_id "
                   + "JOIN employees e ON e.employee_id = a.employee_id "
                   + "WHERE (? IS NULL OR a.adjustment_date >= ?) AND (? IS NULL OR a.adjustment_date <= ?) "
                   + "ORDER BY a.adjustment_date, a.adjustment_id";
        return run("Stock Adjustment Report", sql, from, to,
                   "Adjustment No.", "Date", "Product", "Variety", "Type", "Quantity (kg)", "Reason", "Adjusted By");
    }

    /** Stock-on-Hand summary: every product with its current stock and stock value. */
    public ReportTable stockOnHand() throws SQLException {
        String sql = "SELECT product_id, product_name, variety, unit, current_stock, selling_price, "
                   + "current_stock * selling_price FROM products ORDER BY variety, product_name";
        List<Object[]> rows = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement st = c.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                rows.add(readRow(rs, 7));
            }
        }
        return new ReportTable("Stock-on-Hand Summary",
            Arrays.asList("Product ID", "Product", "Variety", "Unit", "On Hand", "Price (PHP)", "Stock Value (PHP)"), rows);
    }

    /**
     * Stock Card for one product: every receipt, issuance and adjustment in date order
     * with a running balance. The opening balance is what the stock was before the
     * first listed movement, worked out as current stock minus all later movements.
     * The date range only trims which rows are shown; balances are always correct.
     */
    public ReportTable stockCard(int productId, LocalDate from, LocalDate to) throws SQLException {
        String sql =
            "SELECT m.move_date, m.reference, m.move_type, m.qty_in, m.qty_out FROM ("
          + " SELECT r.receiving_date AS move_date, r.receiving_id AS sort_id, 1 AS sort_type,"
          + "        CONCAT('REC-', r.receiving_id) AS reference, 'Receiving' AS move_type,"
          + "        ri.quantity AS qty_in, 0 AS qty_out"
          + " FROM receiving r JOIN receiving_items ri ON ri.receiving_id = r.receiving_id WHERE ri.product_id = ?"
          + " UNION ALL"
          + " SELECT i.issuance_date, i.issuance_id, 2, CONCAT('ISS-', i.issuance_id, ' (', i.order_reference, ')'),"
          + "        'Issuance', 0, ii.quantity"
          + " FROM issuance i JOIN issuance_items ii ON ii.issuance_id = i.issuance_id WHERE ii.product_id = ?"
          + " UNION ALL"
          + " SELECT a.adjustment_date, a.adjustment_id, 3, CONCAT('ADJ-', a.adjustment_id, ' (', a.reason, ')'),"
          + "        CONCAT('Adjustment ', a.adjustment_type),"
          + "        IF(a.adjustment_type = 'Increase', a.quantity, 0),"
          + "        IF(a.adjustment_type = 'Decrease', a.quantity, 0)"
          + " FROM stock_adjustments a WHERE a.product_id = ?"
          + ") m ORDER BY m.move_date, m.sort_type, m.sort_id";

        BigDecimal currentStock;
        List<Object[]> moves = new ArrayList<>();
        try (Connection c = dataSource.getConnection()) {
            try (PreparedStatement st = c.prepareStatement("SELECT current_stock FROM products WHERE product_id = ?")) {
                st.setInt(1, productId);
                try (ResultSet rs = st.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Product " + productId + " does not exist.");
                    }
                    currentStock = rs.getBigDecimal(1);
                }
            }
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, productId);
                st.setInt(2, productId);
                st.setInt(3, productId);
                try (ResultSet rs = st.executeQuery()) {
                    while (rs.next()) {
                        moves.add(new Object[] { rs.getDate(1).toLocalDate(), rs.getString(2), rs.getString(3),
                                                 rs.getBigDecimal(4), rs.getBigDecimal(5) });
                    }
                }
            }
        }

        BigDecimal balance = currentStock;
        for (Object[] m : moves) {
            balance = balance.subtract((BigDecimal) m[3]).add((BigDecimal) m[4]);
        }
        List<Object[]> rows = new ArrayList<>();
        boolean opened = false;
        for (Object[] m : moves) {
            LocalDate date = (LocalDate) m[0];
            BigDecimal in = (BigDecimal) m[3];
            BigDecimal out = (BigDecimal) m[4];
            boolean visible = (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
            if (visible && !opened) {
                rows.add(new Object[] { from, "", "Opening balance", null, null, balance });
                opened = true;
            }
            balance = balance.add(in).subtract(out);
            if (visible) {
                rows.add(new Object[] { date, m[1], m[2], in.signum() == 0 ? null : in,
                                        out.signum() == 0 ? null : out, balance });
            }
        }
        return new ReportTable("Stock Card",
            Arrays.asList("Date", "Reference", "Type", "In (kg)", "Out (kg)", "Balance (kg)"), rows);
    }

    // ---- helpers ----

    private ReportTable run(String title, String sql, LocalDate from, LocalDate to, String... columns)
            throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement st = c.prepareStatement(sql)) {
            Date f = from == null ? null : Date.valueOf(from);
            Date t = to == null ? null : Date.valueOf(to);
            st.setDate(1, f);
            st.setDate(2, f);
            st.setDate(3, t);
            st.setDate(4, t);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    rows.add(readRow(rs, columns.length));
                }
            }
        }
        return new ReportTable(title, Arrays.asList(columns), rows);
    }

    private Object[] readRow(ResultSet rs, int count) throws SQLException {
        Object[] row = new Object[count];
        for (int i = 0; i < count; i++) {
            Object v = rs.getObject(i + 1);
            row[i] = v instanceof Date ? ((Date) v).toLocalDate() : v;
        }
        return row;
    }
}
