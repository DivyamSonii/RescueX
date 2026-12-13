import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// DAO = Data Access Object. All SQL queries are written in this one file.
public class RescueDAO {

    // INSERT a new emergency call (hospitalId 0 means no choice)
    public void addCall(String name, String location, int severity, int hospitalId) throws SQLException {
        String sql = "INSERT INTO emergency_calls (patient_name, location, severity, hospital_id) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, location);
            ps.setInt(3, severity);
            if (hospitalId == 0) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, hospitalId);
            }
            ps.executeUpdate();
        }
    }

    // SELECT all calls that are still waiting
    public List<EmergencyCall> getPendingCalls() throws SQLException {
        List<EmergencyCall> list = new ArrayList<>();
        String sql = "SELECT * FROM emergency_calls WHERE status = 'PENDING'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new EmergencyCall(rs.getInt("id"), rs.getString("patient_name"),
                        rs.getString("location"), rs.getInt("severity"),
                        rs.getInt("hospital_id")));   // gives 0 if empty (NULL)
            }
        }
        return list;
    }

    // First free ambulance, or null if none is free
    public Ambulance findFreeAmbulance() throws SQLException {
        String sql = "SELECT * FROM ambulances WHERE status = 'AVAILABLE' ORDER BY id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int id = rs.getInt("id");
                String vehicleNo = rs.getString("vehicle_no");
                // Polymorphism: parent type, child object
                if (rs.getString("type").equals("ADVANCED")) {
                    return new AdvancedAmbulance(id, vehicleNo);
                }
                return new BasicAmbulance(id, vehicleNo);
            }
        }
        return null;
    }

    // Nearest hospital (to the patient's location) that has a free bed, or null if all are full
    public Hospital findNearestHospital(String location) throws SQLException {
        Hospital nearest = null;
        int shortest = Integer.MAX_VALUE;
        String sql = "SELECT * FROM hospitals WHERE available_beds > 0 ORDER BY id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Hospital h = new Hospital(rs.getInt("id"), rs.getString("name"),
                        rs.getString("area"), rs.getInt("available_beds"));
                int distance = Area.distance(location, h.getArea());
                if (distance < shortest) {   // keeps the first one if distances are equal
                    shortest = distance;
                    nearest = h;
                }
            }
        }
        return nearest;
    }

    // Hospital with the given id, or null if that id does not exist
    public Hospital findHospitalById(int hospitalId) throws SQLException {
        String sql = "SELECT * FROM hospitals WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, hospitalId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Hospital(rs.getInt("id"), rs.getString("name"), rs.getString("area"), rs.getInt("available_beds"));
                }
            }
        }
        return null;
    }

    // TRANSACTION: all three updates happen together, or none of them
    public void assign(int callId, int ambulanceId, int hospitalId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                update(con, "UPDATE ambulances SET status = 'EN_ROUTE' WHERE id = ?", ambulanceId);
                update(con, "UPDATE hospitals SET available_beds = available_beds - 1 WHERE id = ?", hospitalId);
                update(con, "UPDATE emergency_calls SET status = 'DISPATCHED', ambulance_id = ?, hospital_id = ? WHERE id = ?",
                        ambulanceId, hospitalId, callId);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public void setAmbulanceStatus(int ambulanceId, String status) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            update(con, "UPDATE ambulances SET status = ? WHERE id = ?", status, ambulanceId);
        }
    }

    public void completeCall(int callId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            update(con, "UPDATE emergency_calls SET status = 'COMPLETED' WHERE id = ?", callId);
        }
    }

    // Puts the data back to the starting state (useful before a demo)
    public void reset() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            update(con, "DELETE FROM emergency_calls");
            update(con, "UPDATE ambulances SET status = 'AVAILABLE'");
            update(con, "UPDATE hospitals SET available_beds = 5 WHERE id = 1");
            update(con, "UPDATE hospitals SET available_beds = 4 WHERE id = 2");
        }
    }

    // INSERT a new hospital
    public void addHospital(String name, String area, int beds) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            update(con, "INSERT INTO hospitals (name, area, available_beds) VALUES (?, ?, ?)", name, area, beds);
        }
    }

    // INSERT a new ambulance (it starts as AVAILABLE)
    public void addAmbulance(String vehicleNo, String type) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            update(con, "INSERT INTO ambulances (vehicle_no, type) VALUES (?, ?)", vehicleNo, type);
        }
    }

    // true if an ambulance with this vehicle number is already saved
    public boolean ambulanceExists(String vehicleNo) throws SQLException {
        String sql = "SELECT id FROM ambulances WHERE vehicle_no = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, vehicleNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // The call with this id, but only if it is still PENDING (otherwise null)
    public EmergencyCall findPendingCall(int callId) throws SQLException {
        String sql = "SELECT * FROM emergency_calls WHERE id = ? AND status = 'PENDING'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, callId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new EmergencyCall(rs.getInt("id"), rs.getString("patient_name"),
                            rs.getString("location"), rs.getInt("severity"), rs.getInt("hospital_id"));
                }
            }
        }
        return null;
    }

    // UPDATE a pending call. Returns how many rows changed (0 if it is not pending any more).
    public int updateCall(int callId, String location, int severity, int hospitalId) throws SQLException {
        String sql = "UPDATE emergency_calls SET location = ?, severity = ?, hospital_id = ? "
                + "WHERE id = ? AND status = 'PENDING'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, location);
            ps.setInt(2, severity);
            if (hospitalId == 0) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, hospitalId);
            }
            ps.setInt(4, callId);
            return ps.executeUpdate();
        }
    }

    // LEFT JOIN: show every call, even if no ambulance is assigned yet
    private static final String CALLS_QUERY =
            "SELECT c.id, c.patient_name, c.location, c.severity, c.status, a.vehicle_no, h.name "
            + "FROM emergency_calls c "
            + "LEFT JOIN ambulances a ON c.ambulance_id = a.id "
            + "LEFT JOIN hospitals h ON c.hospital_id = h.id ";

    public void showCalls() throws SQLException {
        printCalls(CALLS_QUERY + "ORDER BY c.id");
    }

    public void showCallsByStatus(String status) throws SQLException {
        printCalls(CALLS_QUERY + "WHERE c.status = ? ORDER BY c.id", status);
    }

    public void showCallsBySeverity(int severity) throws SQLException {
        printCalls(CALLS_QUERY + "WHERE c.severity = ? ORDER BY c.id", severity);
    }

    public void showAmbulances() throws SQLException {
        printTable("SELECT id, vehicle_no, type, status FROM ambulances ORDER BY id", NO_VALUES,
                "%-4s %-12s %-10s %-10s%n", "ID", "Vehicle", "Type", "Status");
    }

    public void showHospitals() throws SQLException {
        printTable("SELECT id, name, area, available_beds FROM hospitals ORDER BY id", NO_VALUES,
                "%-4s %-15s %-12s %-10s%n", "ID", "Hospital", "Area", "Free Beds");
    }

    // COUNT, SUM and GROUP BY give the totals
    public void showSummary() throws SQLException {
        System.out.println("\n--- Calls by status ---");
        printTable("SELECT status, COUNT(*) FROM emergency_calls GROUP BY status ORDER BY status", NO_VALUES,
                "%-12s %-6s%n", "Status", "Calls");
        System.out.println("\n--- Calls by severity ---");
        printTable("SELECT severity, COUNT(*) FROM emergency_calls GROUP BY severity ORDER BY severity", NO_VALUES,
                "%-12s %-6s%n", "Severity", "Calls");
        System.out.println("\n--- Ambulances by status ---");
        printTable("SELECT status, COUNT(*) FROM ambulances GROUP BY status ORDER BY status", NO_VALUES,
                "%-12s %-6s%n", "Status", "Count");
        System.out.println("\n--- Hospitals ---");
        printTable("SELECT COUNT(*), SUM(available_beds) FROM hospitals", NO_VALUES,
                "%-12s %-10s%n", "Hospitals", "Free Beds");
    }

    private static final Object[] NO_VALUES = {};

    private void printCalls(String sql, Object... values) throws SQLException {
        printTable(sql, values, "%-4s %-15s %-12s %-9s %-11s %-12s %-15s%n",
                "ID", "Patient", "Location", "Severity", "Status", "Ambulance", "Hospital");
    }

    // Helper: runs INSERT / UPDATE / DELETE, fills the ? marks in order,
    // and returns how many rows were changed
    private int update(Connection con, String sql, Object... values) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setObject(i + 1, values[i]);
            }
            return ps.executeUpdate();
        }
    }

    // Helper: runs a SELECT (filling its ? marks) and prints the rows as a table
    private void printTable(String sql, Object[] values, String format, String... headings) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setObject(i + 1, values[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println();
                System.out.printf(format, (Object[]) headings);
                boolean empty = true;
                while (rs.next()) {
                    Object[] row = new Object[headings.length];
                    for (int i = 0; i < row.length; i++) {
                        String value = rs.getString(i + 1);
                        row[i] = (value == null) ? "-" : value;
                    }
                    System.out.printf(format, row);
                    empty = false;
                }
                if (empty) {
                    System.out.println("(no records)");
                }
            }
        }
    }
}
