package dao;
 
import model.PayrollRun;
import util.DBConnection;
import java.sql.*;
import java.time.LocalDate;
 
public class PayrollRunDAO {
 
    // Create or return existing run for the given month/year
    public PayrollRun createOrGet(int month, int year) throws SQLException {
        String sel = "SELECT * FROM payroll_run WHERE month=? AND year=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sel)) {
            ps.setInt(1, month); ps.setInt(2, year);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return map(rs);
        }
        // Not found — create it
        String ins = "INSERT INTO payroll_run (month,year,run_date,status) VALUES (?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                 .prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt   (1, month);
            ps.setInt   (2, year);
            ps.setDate  (3, Date.valueOf(LocalDate.now()));
            ps.setString(4, "DRAFT");
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                PayrollRun run = new PayrollRun();
                run.setRunId  (keys.getInt(1));
                run.setMonth  (month);
                run.setYear   (year);
                run.setRunDate(LocalDate.now());
                run.setStatus ("DRAFT");
                return run;
            }
        }
        throw new SQLException("Failed to create payroll run");
    }
 
    public void updateStatus(int runId, String status) throws SQLException {
        String sql = "UPDATE payroll_run SET status=? WHERE run_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, status); ps.setInt(2, runId);
            ps.executeUpdate();
        }
    }
 
    private PayrollRun map(ResultSet rs) throws SQLException {
        PayrollRun r = new PayrollRun();
        r.setRunId  (rs.getInt   ("run_id"));
        r.setMonth  (rs.getInt   ("month"));
        r.setYear   (rs.getInt   ("year"));
        r.setRunDate(rs.getDate  ("run_date").toLocalDate());
        r.setStatus (rs.getString("status"));
        return r;
    }
}
