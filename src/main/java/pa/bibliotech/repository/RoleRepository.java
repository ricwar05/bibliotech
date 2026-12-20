package pa.bibliotech.repository;

import java.util.List;
import java.util.Optional;

import pa.bibliotech.domain.Role;

public interface RoleRepository {
    List<Role> findAll();
    Optional<Role> findById(long id);
    Optional<Role> findByName(String name);
    /** Guarda el rol junto con sus permisos. */
    Role save(Role role);
    /** Actualiza nombre, descripción y reemplaza los permisos. */
    void update(Role role);
    void deleteById(long id);
    int countUsers(long roleId);
}
