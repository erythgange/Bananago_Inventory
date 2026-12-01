package ph.bananago.service;

import ph.bananago.dao.EmployeeDAO;
import ph.bananago.model.Employee;
import java.sql.SQLException;
import java.util.List;

/** Business rules for the Employee Registry. */
public class EmployeeService {
    private final EmployeeDAO employeeDAO;

    public EmployeeService() {
        this(new EmployeeDAO());
    }

    public EmployeeService(EmployeeDAO employeeDAO) {
        this.employeeDAO = employeeDAO;
    }

    public List<Employee> getAllEmployees() throws ServiceException {
        try {
            return employeeDAO.findAll();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load employees");
        }
    }

    public Employee addEmployee(String name, String position, String contactNumber) throws ServiceException {
        Employee employee = validate(name, position, contactNumber);
        try {
            employeeDAO.insert(employee);
            return employee;
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "add employee");
        }
    }

    public void updateEmployee(int employeeId, String name, String position, String contactNumber)
            throws ServiceException {
        Validator.selected(employeeId, "employee");
        Employee employee = validate(name, position, contactNumber);
        employee.setEmployeeId(employeeId);
        try {
            if (!employeeDAO.update(employee)) {
                throw new ServiceException("Employee not found. It may have been deleted.");
            }
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "update employee");
        }
    }

    public void deleteEmployee(int employeeId) throws ServiceException {
        Validator.selected(employeeId, "employee");
        try {
            if (!employeeDAO.delete(employeeId)) {
                throw new ServiceException("Employee not found. It may have been deleted.");
            }
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "delete employee");
        }
    }

    private Employee validate(String name, String position, String contactNumber) throws ServiceException {
        return new Employee(
            Validator.required(name, "Employee name", 100),
            Validator.required(position, "Position", 50),
            Validator.contactNumber(contactNumber)
        );
    }
}
