package model;
 
import java.time.LocalDate;
 
public class PayrollRun {
    private int runId;
    private int month;
    private int year;
    private LocalDate runDate;
    private String status;   // DRAFT | PROCESSED | PAID
 
    public int getRunId()          { return runId; }
    public int getMonth()          { return month; }
    public int getYear()           { return year; }
    public LocalDate getRunDate()  { return runDate; }
    public String getStatus()      { return status; }
 
    public void setRunId(int id)         { this.runId = id; }
    public void setMonth(int m)          { this.month = m; }
    public void setYear(int y)           { this.year = y; }
    public void setRunDate(LocalDate d)  { this.runDate = d; }
    public void setStatus(String s)      { this.status = s; }
}
