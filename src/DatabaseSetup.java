import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;

// Creates the tables and starting data when the program starts
public class DatabaseSetup {

        public static void createTables() throws SQLException {
                try (Connection con = DBConnection.getConnection();
                                Statement st = con.createStatement()) {

                        // IF NOT EXISTS: creates the table only the first time
                        st.executeUpdate("CREATE TABLE IF NOT EXISTS ambulances ("
                                        + "id INT PRIMARY KEY AUTO_INCREMENT, "
                                        + "vehicle_no VARCHAR(20) NOT NULL UNIQUE, "
                                        + "type VARCHAR(10) NOT NULL, "
                                        + "status VARCHAR(10) NOT NULL DEFAULT 'AVAILABLE')");

                        st.executeUpdate("CREATE TABLE IF NOT EXISTS hospitals ("
                                        + "id INT PRIMARY KEY AUTO_INCREMENT, "
                                        + "name VARCHAR(50) NOT NULL, "
                                        + "area VARCHAR(30) NOT NULL, "
                                        + "available_beds INT NOT NULL CHECK (available_beds >= 0))");

                        // Check whether the area column already exists
                        ResultSet rs = st.executeQuery(
                                        "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS " +
                                                        "WHERE TABLE_SCHEMA = DATABASE() " +
                                                        "AND TABLE_NAME = 'hospitals' " +
                                                        "AND COLUMN_NAME = 'area'");

                        rs.next();

                        if (rs.getInt(1) == 0) {
                                st.executeUpdate(
                                                "ALTER TABLE hospitals ADD COLUMN area VARCHAR(30) NOT NULL DEFAULT 'Unknown'");
                        }

                        rs.close();

                        // Created last because it refers to the two tables above
                        st.executeUpdate("CREATE TABLE IF NOT EXISTS emergency_calls ("
                                        + "id INT PRIMARY KEY AUTO_INCREMENT, "
                                        + "patient_name VARCHAR(50) NOT NULL, "
                                        + "location VARCHAR(50) NOT NULL, "
                                        + "severity INT NOT NULL CHECK (severity BETWEEN 1 AND 3), "
                                        + "status VARCHAR(12) NOT NULL DEFAULT 'PENDING', "
                                        + "ambulance_id INT, "
                                        + "hospital_id INT, "
                                        + "FOREIGN KEY (ambulance_id) REFERENCES ambulances(id), "
                                        + "FOREIGN KEY (hospital_id) REFERENCES hospitals(id))");

                        // INSERT IGNORE: skips rows that are already there
                        st.executeUpdate("INSERT IGNORE INTO ambulances (id, vehicle_no, type) VALUES "
                                        + "(1, 'PB-65-1001', 'ADVANCED'), "
                                        + "(2, 'PB-65-1002', 'BASIC'), "
                                        + "(3, 'PB-65-1003', 'BASIC')");

                        st.executeUpdate("INSERT IGNORE INTO hospitals (id, name, area, available_beds) VALUES "
                                        + "(1, 'City Hospital', 'Sector 17', 5), "
                                        + "(2, 'Care Hospital', 'Mohali', 4)");
                }
        }
}
