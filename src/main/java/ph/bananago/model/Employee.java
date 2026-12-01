package ph.bananago.model;

public class Employee {
    private int employeeId;
    private String employeeName;
    private String position;
    private String contactNumber;

    public Employee() {}

    public Employee(int employeeId, String employeeName, String position, String contactNumber) {
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.position = position;
        this.contactNumber = contactNumber;
    }

    public Employee(String employeeName, String position, String contactNumber) {
        this(0, employeeName, position, contactNumber);
    }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }

    // Used by JComboBox in the Receiving/Issuance/Adjustment forms.
    @Override
    public String toString() {
        return employeeId + " - " + employeeName;
    }
}
