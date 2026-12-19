package pa.bibliotech.domain;

public class User {
    private long id;
    private final String username;
    private String passwordHash;
    private String fullName;
    private Role role;
    private boolean active;

    public User(long id, String username, String passwordHash, String fullName, Role role, boolean active) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
    }

    /** Un usuario inactivo no tiene ningún permiso. */
    public boolean hasPermission(Permission permission) {
        return active && role != null && role.has(permission);
    }

    public void updateDetails(String fullName, Role role, boolean active) {
        this.fullName = fullName;
        this.role = role;
        this.active = active;
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
}
