package ph.bananago.dao;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.StockAdjustment;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/**
 * Data access for Stock Adjustments.
 *
 * insert() is one database TRANSACTION: the adjustment record and the change to
 * products.current_stock are saved together, or not at all. The product row is
 * locked while a Decrease is checked, so stock can never go below 0.
 * Adjustments are never edited or deleted, so the stock history stays traceable.
 */
public class StockAdjustmentDAO {
    private final DataSource dataSource;

    public StockAdjustmentDAO() {
        this(DatabaseConfig.getDataSource());
    }

    public StockAdjustmentDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Saves the adjustment and increases or decreases the product's stock.
     * @throws InsufficientStockException if a Decrease is more than the stock on hand (nothing is saved)
     */
    public int insert(StockAdjustment adjustment) throws SQLException {
        String lockSql = "SELECT product_name, current_stock FROM products WHERE product_id = ? FOR UPDATE";
        String insertSql = "INSERT INTO stock_adjustments "
                         + "(product_id, employee_id, adjustment_type, quantity, reason, adjustment_date) "
                         + "VALUES (?, ?, ?, ?, ?, ?)";
        String stockSql = "UPDATE products SET current_stock = current_stock + ? WHERE product_id = ?";
        boolean decrease = StockAdjustment.DECREASE.equals(adjustment.getAdjustmentType());

        try (Connection connection = dataSource.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);                    // start transaction
            try {
                try (PreparedStatement lock = connection.prepareStatement(lockSql)) {
                    lock.setInt(1, adjustment.getProductId());
                    try (ResultSet row = lock.executeQuery()) {
                        if (!row.next()) {
                            throw new SQLException("Product " + adjustment.getProductId() + " not found while updating stock.");
                        }
                        BigDecimal available = row.getBigDecimal("current_stock");
                        if (decrease && adjustment.getQuantity().compareTo(available) > 0) {
                            throw new InsufficientStockException("Cannot decrease " + row.getString("product_name")
                                    + " by " + adjustment.getQuantity().toPlainString() + " kg: only "
                                    + available.toPlainString() + " kg in stock (stock cannot go below 0).");
                        }
                    }
                }

                int adjustmentId;
                try (PreparedStatement insert = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    insert.setInt(1, adjustment.getProductId());
                    insert.setInt(2, adjustment.getEmployeeId());
                    insert.setString(3, adjustment.getAdjustmentType());
                    insert.setBigDecimal(4, adjustment.getQuantity());
                    insert.setString(5, adjustment.getReason());
                    insert.setDate(6, Date.valueOf(adjustment.getAdjustmentDate()));
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Insert succeeded but no generated adjustment ID was returned.");
                        }
                        adjustmentId = keys.getInt(1);
                    }
                }

                try (PreparedStatement stock = connection.prepareStatement(stockSql)) {
                    stock.setBigDecimal(1, decrease ? adjustment.getQuantity().negate() : adjustment.getQuantity());
                    stock.setInt(2, adjustment.getProductId());
                    if (stock.executeUpdate() != 1) {
                        throw new SQLException("Product " + adjustment.getProductId() + " not found while updating stock.");
                    }
                }

                connection.commit();                            // everything saved together
                adjustment.setAdjustmentId(adjustmentId);
                return adjustmentId;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();                          // nothing saved
                throw ex;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    /** All adjustments, newest first, with product and employee names. */
    public List<StockAdjustment> findAll() throws SQLException {
        String sql = "SELECT a.adjustment_id, a.product_id, p.product_name, a.employee_id, e.employee_name, "
                   + "       a.adjustment_type, a.quantity, a.reason, a.adjustment_date "
                   + "FROM stock_adjustments a "
                   + "JOIN products p ON p.product_id = a.product_id "
                   + "JOIN employees e ON e.employee_id = a.employee_id "
                   + "ORDER BY a.adjustment_date DESC, a.adjustment_id DESC";
        List<StockAdjustment> adjustments = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                StockAdjustment adjustment = new StockAdjustment();
                adjustment.setAdjustmentId(result.getInt("adjustment_id"));
                adjustment.setProductId(result.getInt("product_id"));
                adjustment.setProductName(result.getString("product_name"));
                adjustment.setEmployeeId(result.getInt("employee_id"));
                adjustment.setEmployeeName(result.getString("employee_name"));
                adjustment.setAdjustmentType(result.getString("adjustment_type"));
                adjustment.setQuantity(result.getBigDecimal("quantity"));
                adjustment.setReason(result.getString("reason"));
                adjustment.setAdjustmentDate(result.getDate("adjustment_date").toLocalDate());
                adjustments.add(adjustment);
            }
        }
        return adjustments;
    }
}
