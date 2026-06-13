package dao;
 
import model.SalaryComponent;
import util.DBConnection;
import java.sql.*;
import java.util.*;
 
public class SalaryComponentDAO {
 
    public void save(SalaryComponent sc) throws SQLException {
        String sql = "INSERT INTO salary_component (emp_id,type,name,amount,is_percentage)"
                   + " VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt   (1, sc.getEmpId());
            ps.setString(2, sc.getType());
            ps.setString(3, sc.getName());
            ps.setDouble(4, sc.getAmount());
            ps.setInt   (5, sc.isPercentage() ? 1 : 0);
            ps.executeUpdate();
        }
    }
 
    public List<SalaryComponent> findByEmployee(int empId) throws SQLException {
        String sql = "SELECT * FROM salary_component WHERE emp_id = ?";
        List<SalaryComponent> list = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, empId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                SalaryComponent sc = new SalaryComponent();
                sc.setComponentId(rs.getInt   ("component_id"));
                sc.setEmpId      (rs.getInt   ("emp_id"));
                sc.setType       (rs.getString("type"));
                sc.setName       (rs.getString("name"));
                sc.setAmount     (rs.getDouble("amount"));
                sc.setPercentage (rs.getInt   ("is_percentage") == 1);
                list.add(sc);
            }
        }
        return list;
    }
}
