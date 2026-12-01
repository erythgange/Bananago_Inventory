package ph.bananago.dao;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Product;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/**
 * CRUD data-access object for the products registry.
 *
 * Note: update() does NOT change current_stock. Stock may only change
 * through Goods Receiving, Stock Issuance, or Stock Adjustment, so every
 * kilo in stock can be traced to a transaction.
 */
public class ProductDAO {
    private static final String SELECT_COLUMNS =
        "SELECT product_id, variety, product_name, unit, selling_price, current_stock FROM products";

    private final DataSource dataSource;

    public ProductDAO() {
        this(DatabaseConfig.getDataSource());
    }

    // Constructor injection also makes DAO testing easier.
    public ProductDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public int insert(Product product) throws SQLException {
        String sql = "INSERT INTO products (variety, product_name, unit, selling_price, current_stock) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, product.getVariety());
            statement.setString(2, product.getProductName());
            statement.setString(3, product.getUnit());
            statement.setBigDecimal(4, product.getSellingPrice());
            statement.setBigDecimal(5, product.getCurrentStock());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    product.setProductId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Insert succeeded but no generated product ID was returned.");
    }

    public Product findById(int productId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE product_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, productId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapRow(result) : null;
            }
        }
    }

    public List<Product> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY variety, product_name";
        List<Product> products = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                products.add(mapRow(result));
            }
        }
        return products;
    }

    /** Updates registry details only. current_stock is intentionally left out. */
    public boolean update(Product product) throws SQLException {
        String sql = "UPDATE products SET variety = ?, product_name = ?, unit = ?, selling_price = ? "
                   + "WHERE product_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product.getVariety());
            statement.setString(2, product.getProductName());
            statement.setString(3, product.getUnit());
            statement.setBigDecimal(4, product.getSellingPrice());
            statement.setInt(5, product.getProductId());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(int productId) throws SQLException {
        String sql = "DELETE FROM products WHERE product_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, productId);
            return statement.executeUpdate() == 1;
        }
    }

    private Product mapRow(ResultSet result) throws SQLException {
        return new Product(
            result.getInt("product_id"),
            result.getString("variety"),
            result.getString("product_name"),
            result.getString("unit"),
            result.getBigDecimal("selling_price"),
            result.getBigDecimal("current_stock")
        );
    }
}
