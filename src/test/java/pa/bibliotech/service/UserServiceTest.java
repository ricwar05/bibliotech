package pa.bibliotech.service;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.Role;
import pa.bibliotech.domain.User;
import pa.bibliotech.exception.BusinessRuleException;

class UserServiceTest {
    private InMemoryUserRepository users;
    private Role admin;
    private Role librarian;
    private UserService service;
    private User root;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        InMemoryRoleRepository roles = new InMemoryRoleRepository();
        admin = roles.put(new Role(0, "Administrador", null, true, EnumSet.allOf(Permission.class)));
        librarian = roles.put(new Role(0, "Bibliotecario", null, false,
                EnumSet.of(Permission.BOOKS, Permission.MEMBERS, Permission.LOANS)));
        service = new UserService(users, roles, 4);
        root = service.create("admin", "Ricardo Guerra", "clave1234", "clave1234", admin.getId());
    }

    @Test
    void creaUsuarioConContrasenaCifrada() {
        User user = service.create("  Maria.Rodriguez ", "María Rodríguez", "segura123", "segura123",
                librarian.getId());

        assertEquals("maria.rodriguez", user.getUsername());
        assertTrue(BCrypt.checkpw("segura123", user.getPasswordHash()));
        assertTrue(user.hasPermission(Permission.LOANS));
        assertFalse(user.hasPermission(Permission.USERS));
    }

    @Test
    void usuarioRepetidoSeRechaza() {
        assertThrows(BusinessRuleException.class,
                () -> service.create("ADMIN", "Otro", "clave1234", "clave1234", librarian.getId()));
    }

    @Test
    void usuarioConEspaciosOSimbolosSeRechaza() {
        assertThrows(BusinessRuleException.class,
                () -> service.create("maria rodriguez", "María", "clave1234", "clave1234", librarian.getId()));
    }

    @Test
    void contrasenaCortaOSinNumerosSeRechaza() {
        assertThrows(BusinessRuleException.class,
                () -> service.create("maria", "María", "corta1", "corta1", librarian.getId()));
        assertThrows(BusinessRuleException.class,
                () -> service.create("maria", "María", "solamenteletras", "solamenteletras", librarian.getId()));
    }

    @Test
    void contrasenasDistintasSeRechazan() {
        assertThrows(BusinessRuleException.class,
                () -> service.create("maria", "María", "clave1234", "clave9999", librarian.getId()));
    }

    @Test
    void noPuedeDesactivarseASiMismo() {
        assertThrows(BusinessRuleException.class,
                () -> service.update(root.getId(), "Ricardo Guerra", admin.getId(), false, root.getId()));
    }

    @Test
    void noPuedeQuitarseElPermisoDeUsuarios() {
        assertThrows(BusinessRuleException.class,
                () -> service.update(root.getId(), "Ricardo Guerra", librarian.getId(), true, root.getId()));
    }

    @Test
    void siempreQuedaUnAdministradorActivo() {
        User other = service.create("maria", "María", "clave1234", "clave1234", admin.getId());

        // María puede quitarle el rol al administrador original porque ella sigue siendo administradora...
        service.update(root.getId(), "Ricardo Guerra", librarian.getId(), true, other.getId());
        // ...pero nadie puede quitárselo a la última administradora.
        assertThrows(BusinessRuleException.class,
                () -> service.update(other.getId(), "María", librarian.getId(), true, root.getId()));
    }

    @Test
    void cambiarContrasenaActualizaElHash() {
        service.changePassword(root.getId(), "nueva5678", "nueva5678");

        assertTrue(BCrypt.checkpw("nueva5678", users.findById(root.getId()).orElseThrow().getPasswordHash()));
    }

    @Test
    void usuarioInactivoNoTienePermisos() {
        User maria = service.create("maria", "María", "clave1234", "clave1234", librarian.getId());
        service.update(maria.getId(), "María", librarian.getId(), false, root.getId());

        assertFalse(users.findById(maria.getId()).orElseThrow().hasPermission(Permission.BOOKS));
    }
}
