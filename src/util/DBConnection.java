package util;
 
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
 
public class DBConnection {
 
    private static Connection connection;
 
    private static final String URL  =
        "jdbc:mysql://localhost:3306/payroll_db?useSSL=false&serverTimezone=Asia/Kolkata";
    private static final String USER = "root";
    private static final String PASS = "Pranali08";  // change this
 
    // Private constructor prevents instantiation
    private DBConnection() {}
 
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(URL, USER, PASS);
            System.out.println("[DB] Connected to payroll_db");
        }
        return connection;
    }
 
    public static void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DB] Connection closed");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
