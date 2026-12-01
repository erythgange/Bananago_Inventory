package ph.bananago.dao;

import ph.bananago.database.DatabaseConfig;
import ph.bananago.model.Employee;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/** CRUD data-access object for the employees registry. Same pattern as ProductDAO. */
public class EmployeeDAO {
    private static final String SELECT_COLUMNS =
        "SELECT employee_id, employee_name, position, contact_number FROM employees";

    private final DataSource dataSource;

    public EmployeeDAO() {
        this(DatabaseConfig.getDataSource());
    }

    public EmployeeDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public int insert(Employee employee) throws SQLException {
        String sql = "INSERT INTO employees (employee_name, position, contact_number) VALUES (?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, employee.getEmployeeName());
            statement.setString(2, employee.getPosition());
            statement.setString(3, employee.getContactNumber());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    employee.setEmployeeId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Insert succeeded but no generated employee ID was returned.");
    }

    public Employee findById(int employeeId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE employee_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, employeeId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapRow(result) : null;
            }
        }
    }

    public List<Employee> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY employee_name";
        List<Employee> employees = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                employees.add(mapRow(result));
            }
        }
        return employees;
    }

    public boolean update(Employee employee) throws SQLException {
        String sql = "UPDATE employees SET employee_name = ?, position = ?, contact_number = ? WHERE employee_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, employee.getEmployeeName());
            statement.setString(2, employee.getPosition());
            statement.setString(3, employee.getContactNumber());
            statement.setInt(4, employee.getEmployeeId());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(int employeeId) throws SQLException {
        String sql = "DELETE FROM employees WHERE employee_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, employeeId);
            return statement.executeUpdate() == 1;
        }
    }

    private Employee mapRow(ResultSet result) throws SQLException {
        return new Employee(
            result.getInt("employee_id"),
            result.getString("employee_name"),
            result.getString("position"),
            result.getString("contact_number")
        );
    }
}
