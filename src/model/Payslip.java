package model;
 
import java.time.LocalDate;
 
public class Payslip {
    private int payslipId;
    private int empId;
    private int runId;
    private double grossSalary;
    private double totalDeductions;
    private double netSalary;
    private double taxDeducted;
    private LocalDate paymentDate;
 
    public int getPayslipId()           { return payslipId; }
    public int getEmpId()               { return empId; }
    public int getRunId()               { return runId; }
    public double getGrossSalary()      { return grossSalary; }
    public double getTotalDeductions()  { return totalDeductions; }
    public double getNetSalary()        { return netSalary; }
    public double getTaxDeducted()      { return taxDeducted; }
    public LocalDate getPaymentDate()   { return paymentDate; }
 
    public void setPayslipId(int id)          { this.payslipId = id; }
    public void setEmpId(int id)              { this.empId = id; }
    public void setRunId(int id)              { this.runId = id; }
    public void setGrossSalary(double g)      { this.grossSalary = g; }
    public void setTotalDeductions(double t)  { this.totalDeductions = t; }
    public void setNetSalary(double n)        { this.netSalary = n; }
    public void setTaxDeducted(double t)      { this.taxDeducted = t; }
    public void setPaymentDate(LocalDate d)   { this.paymentDate = d; }
}