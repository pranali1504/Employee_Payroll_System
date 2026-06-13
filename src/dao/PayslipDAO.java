package dao;
 
import model.Payslip;
import util.DBConnection;
import java.sql.*;
import java.sql.Date;
import java.util.*;
 
public class PayslipDAO {
 
    // Save or update (idempotent — safe to re-run payroll)
    public void save(Payslip p) throws SQLException {
        String sql =
            "INSERT INTO payslip (emp_id,run_id,gross_salary,total_deductions,net_salary,tax_deducted,payment_date)"
          + " VALUES (?,?,?,?,?,?,?)"
          + " ON DUPLICATE KEY UPDATE"
          + "   gross_salary=VALUES(gross_salary),"
          + "   total_deductions=VALUES(total_deductions),"
          + "   net_salary=VALUES(net_salary),"
          + "   tax_deducted=VALUES(tax_deducted)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt   (1, p.getEmpId());
            ps.setInt   (2, p.getRunId());
            ps.setDouble(3, p.getGrossSalary());
            ps.setDouble(4, p.getTotalDeductions());
            ps.setDouble(5, p.getNetSalary());
            ps.setDouble(6, p.getTaxDeducted());
            ps.setDate  (7, Date.valueOf(p.getPaymentDate()));
            ps.executeUpdate();
        }
    }
 
    // Fetch all payslips for a given run
    public List<Payslip> findByRun(int runId) throws SQLException {
        String sql = "SELECT * FROM payslip WHERE run_id=?";
        List<Payslip> list = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, runId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }
 
    // Fetch one payslip for an employee in a specific run
    public Payslip findByEmpAndRun(int empId, int runId) throws SQLException {
        String sql = "SELECT * FROM payslip WHERE emp_id=? AND run_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, empId); ps.setInt(2, runId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return map(rs);
        }
        return null;
    }
 
    private Payslip map(ResultSet rs) throws SQLException {
        Payslip p = new Payslip();
        p.setPayslipId      (rs.getInt   ("payslip_id"));
        p.setEmpId          (rs.getInt   ("emp_id"));
        p.setRunId          (rs.getInt   ("run_id"));
        p.setGrossSalary    (rs.getDouble("gross_salary"));
        p.setTotalDeductions(rs.getDouble("total_deductions"));
        p.setNetSalary      (rs.getDouble("net_salary"));
        p.setTaxDeducted    (rs.getDouble("tax_deducted"));
        p.setPaymentDate    (rs.getDate  ("payment_date").toLocalDate());
        return p;
    }
}
