// One emergency request. Comparable decides which call is handled first.
public class EmergencyCall implements Comparable<EmergencyCall> {

    // private fields = Encapsulation
    private int id;
    private String patientName;
    private String location;
    private int severity;   // 1 = Critical, 2 = Serious, 3 = Normal

    private int hospitalId; // hospital chosen by the patient, 0 = any hospital

    public EmergencyCall(int id, String patientName, String location, int severity, int hospitalId) {
        this.id = id;
        this.patientName = patientName;
        this.location = location;
        this.severity = severity;
        this.hospitalId = hospitalId;
    }

    public int getId()             { return id; }
    public String getPatientName() { return patientName; }
    public String getLocation()    { return location; }
    public int getSeverity()       { return severity; }
    public int getHospitalId()     { return hospitalId; }

    // Smaller severity number comes first. If equal, the older call comes first.
    @Override
    public int compareTo(EmergencyCall other) {
        if (severity != other.severity) {
            return Integer.compare(severity, other.severity);
        }
        return Integer.compare(id, other.id);
    }
}
