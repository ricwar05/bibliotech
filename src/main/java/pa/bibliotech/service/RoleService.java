package pa.bibliotech.service;

import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.Role;
import pa.bibliotech.exception.BusinessRuleException;
import pa.bibliotech.exception.EntityNotFoundException;
import pa.bibliotech.repository.RoleRepository;

public class RoleService {
    private static final Logger LOGGER = Logger.getLogger(RoleService.class.getName());
    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public List<Role> listAll() {
        return roleRepository.findAll();
    }

    public int countUsers(long roleId) {
        return roleRepository.countUsers(roleId);
    }

    public Role create(String name, String description, Set<Permission> permissions) {
        String cleanName = validateName(name);
        if (roleRepository.findByName(cleanName).isPresent()) {
            throw new BusinessRuleException("Ya existe un rol llamado " + cleanName);
        }
        validatePermissions(permissions);
        Role role = new Role(0, cleanName, cleanDescription(description), false, permissions);
        Role saved = roleRepository.save(role);
        LOGGER.info("Rol creado: " + cleanName);
        return saved;
    }

    public Role update(long roleId, String name, String description, Set<Permission> permissions) {
        Role role = findRole(roleId);
        if (role.isSystemRole()) {
            // Solo se puede cambiar la descripción: el nombre y los permisos completos se mantienen
            // para que siempre exista un rol capaz de administrar el sistema.
            role.update(role.getName(), cleanDescription(description), Set.copyOf(role.getPermissions()));
        } else {
            String cleanName = validateName(name);
            roleRepository.findByName(cleanName)
                    .filter(other -> other.getId() != roleId)
                    .ifPresent(other -> {
                        throw new BusinessRuleException("Ya existe un rol llamado " + cleanName);
                    });
            validatePermissions(permissions);
            role.update(cleanName, cleanDescription(description), permissions);
        }
        roleRepository.update(role);
        LOGGER.info("Rol actualizado: " + role.getName());
        return role;
    }

    public void delete(long roleId) {
        Role role = findRole(roleId);
        if (role.isSystemRole()) {
            throw new BusinessRuleException("El rol " + role.getName() + " es del sistema y no se puede eliminar");
        }
        int users = roleRepository.countUsers(roleId);
        if (users > 0) {
            throw new BusinessRuleException("No se puede eliminar: " + users
                    + (users == 1 ? " usuario tiene" : " usuarios tienen") + " este rol");
        }
        roleRepository.deleteById(roleId);
        LOGGER.info("Rol eliminado: " + role.getName());
    }

    private Role findRole(long roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("No existe el rol con id " + roleId));
    }

    private static String validateName(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty() || clean.length() > 50) {
            throw new BusinessRuleException("El nombre del rol es obligatorio (máximo 50 caracteres)");
        }
        return clean;
    }

    private static String cleanDescription(String description) {
        String clean = description == null ? "" : description.trim();
        if (clean.length() > 200) {
            throw new BusinessRuleException("La descripción admite máximo 200 caracteres");
        }
        return clean.isEmpty() ? null : clean;
    }

    private static void validatePermissions(Set<Permission> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            throw new BusinessRuleException("Elija al menos un permiso para el rol");
        }
    }
}
