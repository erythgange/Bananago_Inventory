package ph.bananago.dao;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Supplier;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/** CRUD data-access object for the suppliers registry. Same pattern as ProductDAO. */
public class SupplierDAO {
    private static final String SELECT_COLUMNS =
        "SELECT supplier_id, supplier_name, contact_number, address FROM suppliers";

    private final DataSource dataSource;

    public SupplierDAO() {
        this(DatabaseConfig.getDataSource());
    }

    public SupplierDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public int insert(Supplier supplier) throws SQLException {
        String sql = "INSERT INTO suppliers (supplier_name, contact_number, address) VALUES (?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, supplier.getSupplierName());
            statement.setString(2, supplier.getContactNumber());
            statement.setString(3, supplier.getAddress());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    supplier.setSupplierId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Insert succeeded but no generated supplier ID was returned.");
    }

    public Supplier findById(int supplierId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE supplier_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, supplierId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapRow(result) : null;
            }
        }
    }

    public List<Supplier> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY supplier_name";
        List<Supplier> suppliers = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                suppliers.add(mapRow(result));
            }
        }
        return suppliers;
    }

    public boolean update(Supplier supplier) throws SQLException {
        String sql = "UPDATE suppliers SET supplier_name = ?, contact_number = ?, address = ? WHERE supplier_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, supplier.getSupplierName());
            statement.setString(2, supplier.getContactNumber());
            statement.setString(3, supplier.getAddress());
            statement.setInt(4, supplier.getSupplierId());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(int supplierId) throws SQLException {
        String sql = "DELETE FROM suppliers WHERE supplier_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, supplierId);
            return statement.executeUpdate() == 1;
        }
    }

    private Supplier mapRow(ResultSet result) throws SQLException {
        return new Supplier(
            result.getInt("supplier_id"),
            result.getString("supplier_name"),
            result.getString("contact_number"),
            result.getString("address")
        );
    }
}
