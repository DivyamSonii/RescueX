// Inheritance: AdvancedAmbulance is an Ambulance
public class AdvancedAmbulance extends Ambulance {

    public AdvancedAmbulance(int id, String vehicleNo) {
        super(id, vehicleNo);
    }

    @Override
    public String getType() { return "ADVANCED"; }

    @Override
    public String getEquipment() { return "Ventilator and defibrillator"; }
}
