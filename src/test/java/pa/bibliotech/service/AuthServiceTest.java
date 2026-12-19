package pa.bibliotech.service;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import pa.bibliotech.domain.User;

class AuthServiceTest {
    // Costo bajo de BCrypt solo para que las pruebas sean rápidas.
    private static final String HASH = BCrypt.hashpw("secreta123", BCrypt.gensalt(4));

    private final Map<String, User> users = Map.of(
            "admin", new User(1, "admin", HASH, "Administrador", "ADMIN", true),
            "inactivo", new User(2, "inactivo", HASH, "Usuario Inactivo", "LIBRARIAN", false));
    private final AuthService service =
            new AuthService(username -> Optional.ofNullable(users.get(username)));

    @Test
    void credencialesCorrectasInicianSesion() {
        Optional<User> user = service.authenticate("admin", "secreta123");
        assertEquals("ADMIN", user.orElseThrow().getRole());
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
