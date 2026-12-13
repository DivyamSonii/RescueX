// Inheritance: BasicAmbulance is an Ambulance
public class BasicAmbulance extends Ambulance {

    public BasicAmbulance(int id, String vehicleNo) {
        super(id, vehicleNo);
    }

    @Override
    public String getType() { return "BASIC"; }

    @Override
    public String getEquipment() { return "First aid kit and oxygen"; }
}
