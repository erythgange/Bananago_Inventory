package ph.bananago.dao;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Issuance;
import ph.bananago.model.IssuanceItem;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/**
 * Data access for Stock Issuance (one issuance header -> many issuance items).
 *
 * insert() is one database TRANSACTION: the header, every item, and every
 * stock decrease are saved together, or none of them are (rollback).
 * Each product row is LOCKED (SELECT ... FOR UPDATE) while its stock is checked,
 * so two users cannot issue the same last kilos at the same time.
 * Issuances are never edited or deleted: a mistake is fixed with a Stock Adjustment.
 */
public class IssuanceDAO {
    private final DataSource dataSource;

    public IssuanceDAO() {
        this(DatabaseConfig.getDataSource());
    }

    public IssuanceDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Saves the issuance, its items, and subtracts the quantities from products.current_stock.
     * @throws InsufficientStockException if any line is more than the stock on hand (nothing is saved)
     */
    public int insert(Issuance issuance) throws SQLException {
        String headerSql = "INSERT INTO issuance (order_reference, employee_id, issuance_date) VALUES (?, ?, ?)";
        String itemSql = "INSERT INTO issuance_items (issuance_id, product_id, quantity) VALUES (?, ?, ?)";
        String lockSql = "SELECT product_name, current_stock FROM products WHERE product_id = ? FOR UPDATE";
        String stockSql = "UPDATE products SET current_stock = current_stock - ? WHERE product_id = ?";

        try (Connection connection = dataSource.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);                    // start transaction
            try {
                int issuanceId;
                try (PreparedStatement header = connection.prepareStatement(headerSql, Statement.RETURN_GENERATED_KEYS)) {
                    header.setString(1, issuance.getOrderReference());
                    header.setInt(2, issuance.getEmployeeId());
                    header.setDate(3, Date.valueOf(issuance.getIssuanceDate()));
                    header.executeUpdate();
                    try (ResultSet keys = header.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Insert succeeded but no generated issuance ID was returned.");
                        }
                        issuanceId = keys.getInt(1);
                    }
                }

                try (PreparedStatement item = connection.prepareStatement(itemSql);
                     PreparedStatement lock = connection.prepareStatement(lockSql);
                     PreparedStatement stock = connection.prepareStatement(stockSql)) {
                    for (IssuanceItem line : issuance.getItems()) {
                        lock.setInt(1, line.getProductId());
                        try (ResultSet row = lock.executeQuery()) {
                            if (!row.next()) {
                                throw new SQLException("Product " + line.getProductId() + " not found while updating stock.");
                            }
                            BigDecimal available = row.getBigDecimal("current_stock");
                            if (line.getQuantity().compareTo(available) > 0) {
                                throw new InsufficientStockException("Not enough stock for "
                                        + row.getString("product_name") + ": only " + available.toPlainString()
                                        + " kg available, but " + line.getQuantity().toPlainString() + " kg requested.");
                            }
                        }

                        item.setInt(1, issuanceId);
                        item.setInt(2, line.getProductId());
                        item.setBigDecimal(3, line.getQuantity());
                        item.executeUpdate();

                        stock.setBigDecimal(1, line.getQuantity());
                        stock.setInt(2, line.getProductId());
                        if (stock.executeUpdate() != 1) {
                            throw new SQLException("Product " + line.getProductId() + " not found while updating stock.");
                        }
                    }
                }

                connection.commit();                            // everything saved together
                issuance.setIssuanceId(issuanceId);
                return issuanceId;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();                          // nothing saved
                throw ex;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    /** Suggests the next order reference, e.g. BGO-0007 (the user may still change it). */
    public String suggestNextReference() throws SQLException {
        String sql = "SELECT COALESCE(MAX(issuance_id), 0) + 1 FROM issuance";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return String.format("BGO-%04d", result.getInt(1));
        }
    }

    /** All issuances (headers only), newest first, with employee name and total kg. */
    public List<Issuance> findAll() throws SQLException {
        String sql = "SELECT i.issuance_id, i.order_reference, i.employee_id, e.employee_name, "
                   + "       i.issuance_date, COALESCE(SUM(ii.quantity), 0) AS total_quantity "
                   + "FROM issuance i "
                   + "JOIN employees e ON e.employee_id = i.employee_id "
                   + "LEFT JOIN issuance_items ii ON ii.issuance_id = i.issuance_id "
                   + "GROUP BY i.issuance_id, i.order_reference, i.employee_id, e.employee_name, i.issuance_date "
                   + "ORDER BY i.issuance_date DESC, i.issuance_id DESC";
        List<Issuance> issuances = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Issuance issuance = new Issuance();
                issuance.setIssuanceId(result.getInt("issuance_id"));
                issuance.setOrderReference(result.getString("order_reference"));
                issuance.setEmployeeId(result.getInt("employee_id"));
                issuance.setEmployeeName(result.getString("employee_name"));
                issuance.setIssuanceDate(result.getDate("issuance_date").toLocalDate());
                issuance.setTotalQuantity(result.getBigDecimal("total_quantity"));
                issuances.add(issuance);
            }
        }
        return issuances;
    }

    /** The item lines of one issuance (the "many" side), with product names. */
    public List<IssuanceItem> findItems(int issuanceId) throws SQLException {
        String sql = "SELECT ii.issuance_item_id, ii.issuance_id, ii.product_id, p.product_name, ii.quantity "
                   + "FROM issuance_items ii "
                   + "JOIN products p ON p.product_id = ii.product_id "
                   + "WHERE ii.issuance_id = ? ORDER BY ii.issuance_item_id";
        List<IssuanceItem> items = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, issuanceId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    IssuanceItem item = new IssuanceItem();
                    item.setIssuanceItemId(result.getInt("issuance_item_id"));
                    item.setIssuanceId(result.getInt("issuance_id"));
                    item.setProductId(result.getInt("product_id"));
                    item.setProductName(result.getString("product_name"));
                    item.setQuantity(result.getBigDecimal("quantity"));
                    items.add(item);
                }
            }
        }
        return items;
    }
}
