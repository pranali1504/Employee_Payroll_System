package model;
 
import java.time.LocalDate;
 
public class Employee {
    private int empId;
    private String name;
    private String email;
    private String designation;
    private int deptId;
    private double basicSalary;
    private LocalDate joiningDate;
    private String status;  // ACTIVE | INACTIVE
 
    // ── Getters ──────────────────────────────────
    public int getEmpId()           { return empId; }
    public String getName()         { return name; }
    public String getEmail()        { return email; }
    public String getDesignation()  { return designation; }
    public int getDeptId()          { return deptId; }
    public double getBasicSalary()  { return basicSalary; }
    public LocalDate getJoiningDate(){ return joiningDate; }
    public String getStatus()       { return status; }
 
    // ── Setters ──────────────────────────────────
    public void setEmpId(int empId)              { this.empId = empId; }
    public void setName(String name)             { this.name = name; }
    public void setEmail(String email)           { this.email = email; }
    public void setDesignation(String d)         { this.designation = d; }
    public void setDeptId(int deptId)            { this.deptId = deptId; }
    public void setBasicSalary(double s)         { this.basicSalary = s; }
    public void setJoiningDate(LocalDate d)      { this.joiningDate = d; }
    public void setStatus(String status)         { this.status = status; }
 
    @Override
    public String toString() {
        return String.format("[%d] %-20s | %-20s | Basic: %,.0f | %s",
            empId, name, designation, basicSalary, status);
    }
}
