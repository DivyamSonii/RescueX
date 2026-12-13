import java.sql.SQLException;
import java.util.Scanner;

// Starting point of the program: shows the menu
public class Main {

    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) throws InterruptedException {
        RescueDAO dao = new RescueDAO();
        DispatchCenter center = new DispatchCenter(dao);

        try {
            DatabaseSetup.createTables();   // runs once at the start
        } catch (SQLException e) {
            System.out.println("Database setup failed: " + e.getMessage());
            return;
        }

        while (true) {
            System.out.println("\n===== RescueX - Emergency Dispatch System =====");
            System.out.println("1. Add emergency call");
            System.out.println("2. Add 5 sample calls");
            System.out.println("3. Dispatch ambulances");
            System.out.println("4. View emergency calls");
            System.out.println("5. View ambulances");
            System.out.println("6. View hospitals");
            System.out.println("7. Reset data");
            System.out.println("8. Search calls (by status or severity)");
            System.out.println("9. Edit a pending call");
            System.out.println("10. Add hospital");
            System.out.println("11. Add ambulance");
            System.out.println("12. Summary report");
            System.out.println("0. Exit");
            String choice = read("Enter choice: ");

            try {
                switch (choice) {
                    case "1" -> addCall(dao);
                    case "2" -> addSampleCalls(dao);
                    case "3" -> center.dispatchAll();
                    case "4" -> dao.showCalls();
                    case "5" -> dao.showAmbulances();
                    case "6" -> dao.showHospitals();
                    case "7" -> {
                        dao.reset();
                        System.out.println("Data reset done.");
                    }
                    case "8" -> searchCalls(dao);
                    case "9" -> editCall(dao);
                    case "10" -> addHospital(dao);
                    case "11" -> addAmbulance(dao);
                    case "12" -> dao.showSummary();
                    case "0" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice.");
                }
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private static void addCall(RescueDAO dao) throws SQLException {
        String name = read("Patient name: ");
        String location = chooseArea();
        String severity = read("Severity (1 = Critical, 2 = Serious, 3 = Normal): ");

        if (name.isEmpty() || location.isEmpty() || !severity.matches("[123]")) {
            System.out.println("Invalid input. Call not saved.");
            return;
        }
        if (name.length() > 50 || location.length() > 50) {
            System.out.println("Name and location can have at most 50 characters.");
            return;
        }
        int hospitalId = chooseHospital(dao);
        dao.addCall(name, location, Integer.parseInt(severity), hospitalId);
        System.out.println("Call saved.");
    }

    // Shows the areas and asks until a valid number is entered
    private static String chooseArea() {
        System.out.println("\nAreas:");
        for (int i = 1; i <= Area.count(); i++) {
            System.out.println(i + ". " + Area.getName(i));
        }
        while (true) {
            String input = read("Choose area number: ");
            if (input.matches("[0-9]{1,2}")) {
                int number = Integer.parseInt(input);
                if (number >= 1 && number <= Area.count()) {
                    return Area.getName(number);
                }
            }
            System.out.println("Invalid area. Try again.");
        }
    }

    // Shows the hospitals and asks until a valid choice is entered
    private static int chooseHospital(RescueDAO dao) throws SQLException {
        dao.showHospitals();
        while (true) {
            String input = read("Enter hospital ID (0 = any hospital): ");
            if (input.equals("0")) {
                return 0;
            }
            if (input.matches("[0-9]{1,6}")) {
                Hospital hospital = dao.findHospitalById(Integer.parseInt(input));
                if (hospital != null) {
                    if (hospital.getAvailableBeds() > 0) {
                        System.out.println("Selected: " + hospital.getName());
                        return hospital.getId();
                    }
                    System.out.println(hospital.getName() + " has no free bed. Choose another, or enter 0.");
                    continue;
                }
            }
            System.out.println("Invalid hospital ID. Try again.");
        }
    }

    private static void addSampleCalls(RescueDAO dao) throws SQLException {
        dao.addCall("Aman", "Sector 17", 3, 1);
        dao.addCall("Priya", "Rajpura", 1, 2);
        dao.addCall("Rahul", "Zirakpur", 2, 0);
        dao.addCall("Simran", "Mohali", 1, 1);
        dao.addCall("Karan", "Banur", 3, 2);
        System.out.println("5 sample calls added.");
    }

    private static void addHospital(RescueDAO dao) throws SQLException {
        String name = read("Hospital name: ");
        if (name.isEmpty() || name.length() > 50) {
            System.out.println("Name must have 1 to 50 characters. Hospital not saved.");
            return;
        }
        String area = chooseArea();
        String beds = read("Number of free beds (1 to 999): ");
        if (!beds.matches("[0-9]{1,3}") || Integer.parseInt(beds) < 1) {
            System.out.println("Invalid number of beds. Hospital not saved.");
            return;
        }
        dao.addHospital(name, area, Integer.parseInt(beds));
        System.out.println("Hospital saved.");
    }

    private static void addAmbulance(RescueDAO dao) throws SQLException {
        String vehicleNo = read("Vehicle number (example PB-65-1004): ").toUpperCase();
        if (vehicleNo.isEmpty() || vehicleNo.length() > 20) {
            System.out.println("Vehicle number must have 1 to 20 characters. Ambulance not saved.");
            return;
        }
        if (dao.ambulanceExists(vehicleNo)) {
            System.out.println("This vehicle number already exists. Ambulance not saved.");
            return;
        }
        String type = read("Type (1 = BASIC, 2 = ADVANCED): ");
        if (!type.matches("[12]")) {
            System.out.println("Invalid type. Ambulance not saved.");
            return;
        }
        dao.addAmbulance(vehicleNo, type.equals("2") ? "ADVANCED" : "BASIC");
        System.out.println("Ambulance saved.");
    }

    private static void searchCalls(RescueDAO dao) throws SQLException {
        System.out.println("1. Search by status");
        System.out.println("2. Search by severity");
        String choice = read("Enter choice: ");

        if (choice.equals("1")) {
            String status = read("Status (1 = PENDING, 2 = DISPATCHED, 3 = COMPLETED): ");
            switch (status) {
                case "1" -> dao.showCallsByStatus("PENDING");
                case "2" -> dao.showCallsByStatus("DISPATCHED");
                case "3" -> dao.showCallsByStatus("COMPLETED");
                default -> System.out.println("Invalid status.");
            }
        } else if (choice.equals("2")) {
            String severity = read("Severity (1 = Critical, 2 = Serious, 3 = Normal): ");
            if (severity.matches("[123]")) {
                dao.showCallsBySeverity(Integer.parseInt(severity));
            } else {
                System.out.println("Invalid severity.");
            }
        } else {
            System.out.println("Invalid choice.");
        }
    }

    // Only a PENDING call can be edited. For each detail, the user says whether to change it.
    private static void editCall(RescueDAO dao) throws SQLException {
        dao.showCallsByStatus("PENDING");
        String input = read("Enter ID of the call to edit (0 = go back): ");
        if (input.equals("0")) {
            return;
        }
        EmergencyCall call = null;
        if (input.matches("[0-9]{1,9}")) {
            call = dao.findPendingCall(Integer.parseInt(input));
        }
        if (call == null) {
            System.out.println("No pending call with this ID.");
            return;
        }

        String location = call.getLocation();
        int severity = call.getSeverity();
        int hospitalId = call.getHospitalId();

        if (read("Change location (now " + location + ")? (y/n): ").equalsIgnoreCase("y")) {
            location = chooseArea();
        }
        if (read("Change severity (now " + severity + ")? (y/n): ").equalsIgnoreCase("y")) {
            String newSeverity = read("New severity (1 = Critical, 2 = Serious, 3 = Normal): ");
            while (!newSeverity.matches("[123]")) {
                System.out.println("Invalid severity. Try again.");
                newSeverity = read("New severity (1 = Critical, 2 = Serious, 3 = Normal): ");
            }
            severity = Integer.parseInt(newSeverity);
        }
        String hospitalNow = (hospitalId == 0) ? "any" : "ID " + hospitalId;
        if (read("Change hospital (now " + hospitalNow + ")? (y/n): ").equalsIgnoreCase("y")) {
            hospitalId = chooseHospital(dao);
        }

        int rows = dao.updateCall(call.getId(), location, severity, hospitalId);
        if (rows == 1) {
            System.out.println("Call updated.");
        } else {
            System.out.println("Call could not be updated (it may already be dispatched).");
        }
    }

    // Prints a question and returns the answer. Exits if input is closed.
    private static String read(String question) {
        System.out.print(question);
        if (!sc.hasNextLine()) {
            System.exit(0);
        }
        return sc.nextLine().trim();
    }
}
