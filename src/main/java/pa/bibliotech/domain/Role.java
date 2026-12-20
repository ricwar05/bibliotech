package pa.bibliotech.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

public class Role {
    private long id;
    private String name;
    private String description;
    private final boolean systemRole;
    private final EnumSet<Permission> permissions;

    public Role(long id, String name, String description, boolean systemRole, Set<Permission> permissions) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.systemRole = systemRole;
        this.permissions = permissions.isEmpty() ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(permissions);
    }

    public boolean has(Permission permission) {
        return permissions.contains(permission);
    }

    public void update(String name, String description, Set<Permission> permissions) {
        this.name = name;
        this.description = description;
        EnumSet<Permission> copy = permissions.isEmpty()
                ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(permissions);
        this.permissions.clear();
        this.permissions.addAll(copy);
    }

    public String permissionSummary() {
        return permissions.stream().map(Permission::getLabel).collect(Collectors.joining(", "));
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isSystemRole() { return systemRole; }
    public Set<Permission> getPermissions() { return Collections.unmodifiableSet(permissions); }

    @Override
    public String toString() {
        return name;
    }
}
