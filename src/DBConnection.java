import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Gives a connection to the MySQL database
public class DBConnection {

    private static final String URL = 
            "jdbc:mysql://localhost:3306/rescuex?createDatabaseIfNotExist=true";
    private static final String USER = "root";
    private static final String PASSWORD = "root";   // change to YOUR MySQL password

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
