package service;
 
import util.DBConnection;
import java.sql.*;
 
public class ReportService {
 
    // ── Report 1: Monthly payroll summary ─────────────────────────────
    public void monthlyReport(int month, int year) throws SQLException {
        String sql = """
            SELECT COUNT(p.emp_id)         AS headcount,
                   SUM(p.gross_salary)      AS total_gross,
                   SUM(p.total_deductions)  AS total_ded,
                   SUM(p.net_salary)        AS total_net,
                   SUM(p.tax_deducted)      AS total_tds
            FROM payslip p
            JOIN payroll_run r ON r.run_id = p.run_id
            WHERE r.month = ? AND r.year = ?""";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, month); ps.setInt(2, year);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                System.out.println("\n====== Monthly Payroll Report — " + month + "/" + year + " ======");
                System.out.printf("  Employees processed : %d%n",        rs.getInt("headcount"));
                System.out.printf("  Total gross salary  : %,.2f%n",     rs.getDouble("total_gross"));
                System.out.printf("  Total deductions    : %,.2f%n",     rs.getDouble("total_ded"));
                System.out.printf("  Total TDS (tax)     : %,.2f%n",     rs.getDouble("total_tds"));
                System.out.printf("  Net payout          : %,.2f%n",     rs.getDouble("total_net"));
                System.out.println("================================================");
            }
        }
    }
 
    // ── Report 2: Department-wise cost ────────────────────────────────
    public void departmentReport(int month, int year) throws SQLException {
        String sql = """
            SELECT d.name, COUNT(e.emp_id) AS cnt,
                   SUM(p.gross_salary) AS gross, SUM(p.net_salary) AS net
            FROM payslip p
            JOIN employee e ON e.emp_id = p.emp_id
            JOIN department d ON d.dept_id = e.dept_id
            JOIN payroll_run r ON r.run_id = p.run_id
            WHERE r.month=? AND r.year=?
            GROUP BY d.dept_id ORDER BY gross DESC""";
        System.out.println("\n====== Department-wise Cost — " + month + "/" + year + " ======");
        System.out.printf("%-20s %8s %15s %15s%n", "Department","Count","Gross","Net");
        System.out.println("--".repeat(30));
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, month); ps.setInt(2, year);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                System.out.printf("%-20s %8d %,15.2f %,15.2f%n",
                    rs.getString("name"), rs.getInt("cnt"),
                    rs.getDouble("gross"), rs.getDouble("net"));
            }
        }
    }
 
    // ── Report 3: Individual payslip ──────────────────────────────────
    public void printPayslip(int empId, int month, int year) throws SQLException {
        String sql = """
            SELECT e.name, e.designation, e.basic_salary,
                   p.gross_salary, p.total_deductions, p.tax_deducted,
                   p.net_salary, p.payment_date
            FROM payslip p
            JOIN employee e ON e.emp_id = p.emp_id
            JOIN payroll_run r ON r.run_id = p.run_id
            WHERE e.emp_id=? AND r.month=? AND r.year=?""";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, empId); ps.setInt(2, month); ps.setInt(3, year);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                System.out.println("\n╔══════════════════════════════════════╗");
                System.out.println("║         EMPLOYEE PAYSLIP             ║");
                System.out.println("╠══════════════════════════════════════╣");
                System.out.printf ("  Name        : %s%n",    rs.getString("name"));
                System.out.printf ("  Designation : %s%n",    rs.getString("designation"));
                System.out.printf ("  Period      : %d/%d%n", month, year);
                System.out.println("  ─────────────────────────────────────");
                System.out.printf ("  Basic Salary    : %,10.2f%n", rs.getDouble("basic_salary"));
                System.out.printf ("  Gross Salary    : %,10.2f%n", rs.getDouble("gross_salary"));
                System.out.printf ("  TDS (Tax)       : %,10.2f%n", rs.getDouble("tax_deducted"));
                System.out.printf ("  Total Deductions: %,10.2f%n", rs.getDouble("total_deductions"));
                System.out.println("  ─────────────────────────────────────");
                System.out.printf ("  NET TAKE-HOME   : %,10.2f%n", rs.getDouble("net_salary"));
                System.out.printf ("  Payment Date    : %s%n",    rs.getDate("payment_date"));
                System.out.println("╚══════════════════════════════════════╝");
            } else {
                System.out.println("No payslip found for emp " + empId + " in " + month + "/" + year);
            }
        }
    }
}
