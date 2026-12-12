package tansy.model;

public class User {

    public int id;
    public String username;
    public String passwordHash;
    public String fullName;
    public String role; // ADMIN atau OWNER
    public Integer barberId;
    public boolean active;

    public boolean isOwner() {
        return "OWNER".equals(role);
    }

    public String roleLabel() {
        return isOwner() ? "Owner" : "Admin (Kasir)";
    }

    @Override
    public String toString() {
        return fullName;
    }
}
