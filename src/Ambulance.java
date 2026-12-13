// Abstract class (Abstraction): common data of every ambulance
public abstract class Ambulance {

    private int id;
    private String vehicleNo;

    public Ambulance(int id, String vehicleNo) {
        this.id = id;
        this.vehicleNo = vehicleNo;
    }

    public int getId()           { return id; }
    public String getVehicleNo() { return vehicleNo; }

    // Every child class must give its own answer
    public abstract String getType();
    public abstract String getEquipment();
}
