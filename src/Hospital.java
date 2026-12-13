// A hospital, its area and its free beds
public class Hospital {

    private int id;
    private String name;
    private String area;
    private int availableBeds;

    public Hospital(int id, String name, String area, int availableBeds) {
        this.id = id;
        this.name = name;
        this.area = area;
        this.availableBeds = availableBeds;
    }

    public int getId()            { return id; }
    public String getName()       { return name; }
    public String getArea()       { return area; }
    public int getAvailableBeds() { return availableBeds; }
}
