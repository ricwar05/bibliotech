package pa.bibliotech.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;

import pa.bibliotech.domain.Role;
import pa.bibliotech.repository.RoleRepository;

/** Repositorio de roles en memoria para las pruebas. */
class InMemoryRoleRepository implements RoleRepository {
    private final Map<Long, Role> roles = new LinkedHashMap<>();
    private long nextId = 1;
    private ToIntFunction<Long> userCounter = roleId -> 0;

    void countUsersWith(ToIntFunction<Long> counter) {
        this.userCounter = counter;
    }

    /** Agrega un rol tal cual (por ejemplo, el rol de sistema). */
    Role put(Role role) {
        if (role.getId() == 0) {
            role.setId(nextId++);
        }
        nextId = Math.max(nextId, role.getId() + 1);
        roles.put(role.getId(), role);
        return role;
    }

    @Override
    public List<Role> findAll() {
        return new ArrayList<>(roles.values());
    }

    @Override
    public Optional<Role> findById(long id) {
        return Optional.ofNullable(roles.get(id));
    }

    @Override
    public Optional<Role> findByName(String name) {
        return roles.values().stream().filter(r -> r.getName().equalsIgnoreCase(name)).findFirst();
    }

    @Override
    public Role save(Role role) {
        return put(role);
    }

    @Override
    public void update(Role role) {
        roles.put(role.getId(), role);
    }

    @Override
    public void deleteById(long id) {
        roles.remove(id);
    }

    @Override
    public int countUsers(long roleId) {
        return userCounter.applyAsInt(roleId);
    }
}
