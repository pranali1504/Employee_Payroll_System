package dao;
 
import model.Employee;
import util.DBConnection;
import java.sql.*;
import java.sql.Date;
import java.util.*;
 
public class EmployeeDAO {
 
    // Insert a new employee, return the generated emp_id
    public int save(Employee emp) throws SQLException {
        String sql = "INSERT INTO employee (name,email,designation,dept_id,basic_salary,joining_date,status)"
                   + " VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                 .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, emp.getName());
            ps.setString(2, emp.getEmail());
            ps.setString(3, emp.getDesignation());
            ps.setInt   (4, emp.getDeptId());
            ps.setDouble(5, emp.getBasicSalary());
            ps.setDate  (6, Date.valueOf(emp.getJoiningDate()));
            ps.setString(7, emp.getStatus() == null ? "ACTIVE" : emp.getStatus());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        }
        return -1;
    }
 
    // Fetch all active employees
    public List<Employee> findAll() throws SQLException {
        String sql = "SELECT * FROM employee WHERE status = 'ACTIVE' ORDER BY name";
        List<Employee> list = new ArrayList<>();
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }
 
    // Fetch by primary key
    public Employee findById(int empId) throws SQLException {
        String sql = "SELECT * FROM employee WHERE emp_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, empId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return map(rs);
        }
        return null;
    }
 
    // Update basic salary
    public void updateSalary(int empId, double newSalary) throws SQLException {
        String sql = "UPDATE employee SET basic_salary=? WHERE emp_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setDouble(1, newSalary);
            ps.setInt   (2, empId);
            ps.executeUpdate();
        }
    }
 
    // Soft-delete (mark INACTIVE)
    public void deactivate(int empId) throws SQLException {
        String sql = "UPDATE employee SET status='INACTIVE' WHERE emp_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, empId);
            ps.executeUpdate();
        }
    }
 
    // Map ResultSet row → Employee object
    private Employee map(ResultSet rs) throws SQLException {
        Employee e = new Employee();
        e.setEmpId       (rs.getInt   ("emp_id"));
        e.setName        (rs.getString("name"));
        e.setEmail       (rs.getString("email"));
        e.setDesignation (rs.getString("designation"));
        e.setDeptId      (rs.getInt   ("dept_id"));
        e.setBasicSalary (rs.getDouble("basic_salary"));
        e.setJoiningDate (rs.getDate  ("joining_date").toLocalDate());
        e.setStatus      (rs.getString("status"));
        return e;
    }
}
