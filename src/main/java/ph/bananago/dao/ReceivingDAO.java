package ph.bananago.dao;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Receiving;
import ph.bananago.model.ReceivingItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/**
 * Data access for Goods Receiving (one receiving header -> many receiving items).
 *
 * insert() is one database TRANSACTION: the header, every item, and every
 * stock increase are saved together, or none of them are (rollback).
 * Receipts are never edited or deleted: a mistake is fixed with a Stock Adjustment,
 * so the stock history always stays traceable.
 */
public class ReceivingDAO {
    private final DataSource dataSource;

    public ReceivingDAO() {
        this(DatabaseConfig.getDataSource());
    }

    public ReceivingDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Saves the receipt, its items, and adds the quantities to products.current_stock. */
    public int insert(Receiving receiving) throws SQLException {
        String headerSql = "INSERT INTO receiving (supplier_id, employee_id, receiving_date) VALUES (?, ?, ?)";
        String itemSql = "INSERT INTO receiving_items (receiving_id, product_id, quantity) VALUES (?, ?, ?)";
        String stockSql = "UPDATE products SET current_stock = current_stock + ? WHERE product_id = ?";

        try (Connection connection = dataSource.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);                    // start transaction
            try {
                int receivingId;
                try (PreparedStatement header = connection.prepareStatement(headerSql, Statement.RETURN_GENERATED_KEYS)) {
                    header.setInt(1, receiving.getSupplierId());
                    header.setInt(2, receiving.getEmployeeId());
                    header.setDate(3, Date.valueOf(receiving.getReceivingDate()));
                    header.executeUpdate();
                    try (ResultSet keys = header.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Insert succeeded but no generated receiving ID was returned.");
                        }
                        receivingId = keys.getInt(1);
                    }
                }

                try (PreparedStatement item = connection.prepareStatement(itemSql);
                     PreparedStatement stock = connection.prepareStatement(stockSql)) {
                    for (ReceivingItem line : receiving.getItems()) {
                        item.setInt(1, receivingId);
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
                receiving.setReceivingId(receivingId);
                return receivingId;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();                          // nothing saved
                throw ex;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    /** All receipts (headers only), newest first, with supplier/employee names and total kg. */
    public List<Receiving> findAll() throws SQLException {
        String sql = "SELECT r.receiving_id, r.supplier_id, s.supplier_name, r.employee_id, e.employee_name, "
                   + "       r.receiving_date, COALESCE(SUM(ri.quantity), 0) AS total_quantity "
                   + "FROM receiving r "
                   + "JOIN suppliers s ON s.supplier_id = r.supplier_id "
                   + "JOIN employees e ON e.employee_id = r.employee_id "
                   + "LEFT JOIN receiving_items ri ON ri.receiving_id = r.receiving_id "
                   + "GROUP BY r.receiving_id, r.supplier_id, s.supplier_name, r.employee_id, e.employee_name, r.receiving_date "
                   + "ORDER BY r.receiving_date DESC, r.receiving_id DESC";
        List<Receiving> receipts = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Receiving receiving = new Receiving();
                receiving.setReceivingId(result.getInt("receiving_id"));
                receiving.setSupplierId(result.getInt("supplier_id"));
                receiving.setSupplierName(result.getString("supplier_name"));
                receiving.setEmployeeId(result.getInt("employee_id"));
                receiving.setEmployeeName(result.getString("employee_name"));
                receiving.setReceivingDate(result.getDate("receiving_date").toLocalDate());
                receiving.setTotalQuantity(result.getBigDecimal("total_quantity"));
                receipts.add(receiving);
            }
        }
        return receipts;
    }

    /** The item lines of one receipt (the "many" side), with product names. */
    public List<ReceivingItem> findItems(int receivingId) throws SQLException {
        String sql = "SELECT ri.receiving_item_id, ri.receiving_id, ri.product_id, p.product_name, ri.quantity "
                   + "FROM receiving_items ri "
                   + "JOIN products p ON p.product_id = ri.product_id "
                   + "WHERE ri.receiving_id = ? ORDER BY ri.receiving_item_id";
        List<ReceivingItem> items = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, receivingId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    ReceivingItem item = new ReceivingItem();
                    item.setReceivingItemId(result.getInt("receiving_item_id"));
                    item.setReceivingId(result.getInt("receiving_id"));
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
