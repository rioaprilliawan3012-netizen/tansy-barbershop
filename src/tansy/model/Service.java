package tansy.model;

public class Service {

    public int id;
    public int categoryId;
    public String categoryName;
    public String name;
    public long price;
    public boolean active;

    @Override
    public String toString() {
        return name;
    }
}
