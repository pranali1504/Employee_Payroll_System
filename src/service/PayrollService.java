package service;
 
import dao.*;
import model.*;
import util.DBConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.List;
 
public class PayrollService {
 
    private final EmployeeDAO       empDAO   = new EmployeeDAO();
    private final SalaryComponentDAO compDAO = new SalaryComponentDAO();
    private final PayrollRunDAO      runDAO  = new PayrollRunDAO();
    private final PayslipDAO         slipDAO = new PayslipDAO();
 
    /**
     * Run payroll for all ACTIVE employees for the given month/year.
     * All payslips are generated inside a single transaction —
     * if any employee fails, everything rolls back.
     */
    public void runPayroll(int month, int year) throws SQLException {
        Connection conn = DBConnection.getConnection();
        conn.setAutoCommit(false);   // BEGIN TRANSACTION
        try {
            PayrollRun run = runDAO.createOrGet(month, year);
            List<Employee> employees = empDAO.findAll();
 
            if (employees.isEmpty()) {
                System.out.println("No active employees found.");
                conn.rollback();
                return;
            }
 
            System.out.println("\nProcessing payroll for " + employees.size() + " employees...");
            for (Employee emp : employees) {
                Payslip slip = generatePayslip(emp, run);
                slipDAO.save(slip);
                System.out.printf("  %-25s  Gross: %,8.0f  Net: %,8.0f%n",
                    emp.getName(), slip.getGrossSalary(), slip.getNetSalary());
            }
 
            runDAO.updateStatus(run.getRunId(), "PROCESSED");
            conn.commit();           // COMMIT
            System.out.println("\n Payroll committed successfully.");
 
        } catch (SQLException e) {
            conn.rollback();         // ROLLBACK on any error
            System.out.println("ERROR: Payroll rolled back — " + e.getMessage());
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }
 
    // ── Core calculation for one employee ──────────────────────────────
    private Payslip generatePayslip(Employee emp, PayrollRun run) throws SQLException {
        double basic = emp.getBasicSalary();
        double gross = basic;
        double totalDed = 0;
 
        List<SalaryComponent> components = compDAO.findByEmployee(emp.getEmpId());
 
        // Step A: add all EARNING components to gross
        for (SalaryComponent c : components) {
            if ("EARNING".equals(c.getType())) {
                gross += c.isPercentage()
                    ? (basic * c.getAmount() / 100)
                    : c.getAmount();
            }
        }
 
        // Step B: sum all DEDUCTION components
        for (SalaryComponent c : components) {
            if ("DEDUCTION".equals(c.getType())) {
                totalDed += c.isPercentage()
                    ? (basic * c.getAmount() / 100)
                    : c.getAmount();
            }
        }
 
        // Step C: compute monthly income tax (TDS)
        double tax = computeMonthlyTax(gross);
        totalDed += tax;
 
        // Step D: build payslip
        Payslip slip = new Payslip();
        slip.setEmpId          (emp.getEmpId());
        slip.setRunId          (run.getRunId());
        slip.setGrossSalary    (gross);
        slip.setTotalDeductions(totalDed);
        slip.setTaxDeducted    (tax);
        slip.setNetSalary      (gross - totalDed);
        slip.setPaymentDate    (LocalDate.now());
        return slip;
    }
 
    // ── Indian income tax slabs (FY 2024-25 new regime) ───────────────
    private double computeMonthlyTax(double monthlyGross) {
        double annual = monthlyGross * 12;
        double tax;
        if      (annual <= 300_000)  tax = 0;
        else if (annual <= 600_000)  tax = (annual - 300_000) * 0.05;
        else if (annual <= 900_000)  tax = 15_000  + (annual - 600_000) * 0.10;
        else if (annual <= 1_200_000)tax = 45_000  + (annual - 900_000) * 0.15;
        else if (annual <= 1_500_000)tax = 90_000  + (annual - 1_200_000) * 0.20;
        else                         tax = 150_000 + (annual - 1_500_000) * 0.30;
        return tax / 12;   // monthly TDS
    }
}
