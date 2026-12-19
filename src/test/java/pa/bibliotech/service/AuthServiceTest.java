package pa.bibliotech.service;

import java.util.EnumSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.Role;
import pa.bibliotech.domain.User;

class AuthServiceTest {
    // Costo bajo de BCrypt solo para que las pruebas sean rápidas.
    private static final String HASH = BCrypt.hashpw("secreta123", BCrypt.gensalt(4));
    private static final Role ADMIN = new Role(1, "Administrador", null, true, EnumSet.allOf(Permission.class));

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final AuthService service = new AuthService(users);

    AuthServiceTest() {
        users.save(new User(0, "admin", HASH, "Administrador", ADMIN, true));
        users.save(new User(0, "inactivo", HASH, "Usuario Inactivo", ADMIN, false));
    }

    @Test
    void credencialesCorrectasInicianSesion() {
        Optional<User> user = service.authenticate("admin", "secreta123");
        assertEquals("Administrador", user.orElseThrow().getRole().getName());
    }

    @Test
    void espaciosAlrededorDelUsuarioSeIgnoran() {
        assertTrue(service.authenticate("  admin ", "secreta123").isPresent());
    }

    @Test
    void contrasenaIncorrectaSeRechaza() {
        assertTrue(service.authenticate("admin", "otra").isEmpty());
    }

    @Test
    void usuarioInexistenteSeRechaza() {
        assertTrue(service.authenticate("nadie", "secreta123").isEmpty());
    }

    @Test
    void usuarioInactivoNoPuedeEntrar() {
        assertTrue(service.authenticate("inactivo", "secreta123").isEmpty());
    }
}
