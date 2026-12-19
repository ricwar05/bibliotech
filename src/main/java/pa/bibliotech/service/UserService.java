package pa.bibliotech.service;

import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import org.mindrot.jbcrypt.BCrypt;

import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.Role;
import pa.bibliotech.domain.User;
import pa.bibliotech.exception.BusinessRuleException;
import pa.bibliotech.exception.EntityNotFoundException;
import pa.bibliotech.repository.RoleRepository;
import pa.bibliotech.repository.UserRepository;

public class UserService {
    private static final Logger LOGGER = Logger.getLogger(UserService.class.getName());
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,50}");
    private static final int MIN_PASSWORD = 8;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final int bcryptCost;

    public UserService(UserRepository userRepository, RoleRepository roleRepository) {
        this(userRepository, roleRepository, 12);
    }

    /** El costo de BCrypt se puede bajar en las pruebas para que sean rápidas. */
    UserService(UserRepository userRepository, RoleRepository roleRepository, int bcryptCost) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.bcryptCost = bcryptCost;
    }

    public List<User> listAll() {
        return userRepository.findAll();
    }

    public List<Role> listRoles() {
        return roleRepository.findAll();
    }

    public User create(String username, String fullName, String password, String confirmation, long roleId) {
        String cleanUsername = username == null ? "" : username.trim().toLowerCase();
        if (!USERNAME.matcher(cleanUsername).matches()) {
            throw new BusinessRuleException(
                    "El usuario debe tener de 3 a 50 caracteres: letras minúsculas, números, punto, guion o guion bajo");
        }
        if (userRepository.findByUsername(cleanUsername).isPresent()) {
            throw new BusinessRuleException("Ya existe el usuario " + cleanUsername);
        }
        String cleanName = validateName(fullName);
        validatePassword(password, confirmation);
        Role role = findRole(roleId);
        User user = new User(0, cleanUsername, hash(password), cleanName, role, true);
        User saved = userRepository.save(user);
        LOGGER.info("Usuario creado: " + cleanUsername + " con rol " + role.getName());
        return saved;
    }

    /**
     * Cambia nombre, rol y estado. {@code currentUserId} es quien hace el cambio:
     * no puede desactivarse a sí mismo ni quitarse el permiso de administrar usuarios.
     */
    public User update(long userId, String fullName, long roleId, boolean active, long currentUserId) {
        User user = findUser(userId);
        String cleanName = validateName(fullName);
        Role role = findRole(roleId);
        if (userId == currentUserId) {
            if (!active) {
                throw new BusinessRuleException("No puede desactivar su propio usuario");
            }
            if (!role.has(Permission.USERS)) {
                throw new BusinessRuleException(
                        "No puede quitarse a sí mismo el permiso de administrar usuarios");
            }
        }
        boolean losesAdmin = user.hasPermission(Permission.USERS) && !(active && role.has(Permission.USERS));
        if (losesAdmin && countOtherActiveAdmins(userId) == 0) {
            throw new BusinessRuleException("Debe quedar al menos un usuario activo que administre usuarios");
        }
        user.updateDetails(cleanName, role, active);
        userRepository.update(user);
        LOGGER.info("Usuario actualizado: " + user.getUsername());
        return user;
    }

    public void changePassword(long userId, String password, String confirmation) {
        User user = findUser(userId);
        validatePassword(password, confirmation);
        String newHash = hash(password);
        userRepository.updatePassword(userId, newHash);
        user.changePasswordHash(newHash);
        LOGGER.info("Contraseña cambiada para: " + user.getUsername());
    }

    private long countOtherActiveAdmins(long excludedUserId) {
        return userRepository.findAll().stream()
                .filter(u -> u.getId() != excludedUserId)
                .filter(u -> u.hasPermission(Permission.USERS))
                .count();
    }

    private User findUser(long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("No existe el usuario con id " + userId));
    }

    private Role findRole(long roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new BusinessRuleException("Elija un rol válido"));
    }

    private static String validateName(String fullName) {
        String clean = fullName == null ? "" : fullName.trim();
        if (clean.isEmpty() || clean.length() > 120) {
            throw new BusinessRuleException("El nombre completo es obligatorio (máximo 120 caracteres)");
        }
        return clean;
    }

    private static void validatePassword(String password, String confirmation) {
        if (password == null || password.length() < MIN_PASSWORD
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new BusinessRuleException("La contraseña debe tener al menos " + MIN_PASSWORD
                    + " caracteres, con letras y números");
        }
        if (!password.equals(confirmation)) {
            throw new BusinessRuleException("Las contraseñas no coinciden");
        }
    }

    private String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(bcryptCost));
    }
}
