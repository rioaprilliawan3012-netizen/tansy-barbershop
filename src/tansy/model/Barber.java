package tansy.model;

public class Barber {

    public int id;
    public String name;
    public String phone;
    public boolean active;

    @Override
    public String toString() {
        return name;
    }
}
