package model;
 
public class SalaryComponent {
    private int componentId;
    private int empId;
    private String type;      // EARNING | DEDUCTION
    private String name;
    private double amount;
    private boolean isPercentage;
 
    public int getComponentId()       { return componentId; }
    public int getEmpId()             { return empId; }
    public String getType()           { return type; }
    public String getName()           { return name; }
    public double getAmount()         { return amount; }
    public boolean isPercentage()     { return isPercentage; }
 
    public void setComponentId(int id){ this.componentId = id; }
    public void setEmpId(int id)      { this.empId = id; }
    public void setType(String t)     { this.type = t; }
    public void setName(String n)     { this.name = n; }
    public void setAmount(double a)   { this.amount = a; }
    public void setPercentage(boolean p){ this.isPercentage = p; }
}
