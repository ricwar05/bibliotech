package pa.bibliotech.service;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.Role;
import pa.bibliotech.exception.BusinessRuleException;

class RoleServiceTest {
    private InMemoryRoleRepository roles;
    private RoleService service;
    private Role admin;

    @BeforeEach
    void setUp() {
        roles = new InMemoryRoleRepository();
        admin = roles.put(new Role(0, "Administrador", "Todo", true, EnumSet.allOf(Permission.class)));
        service = new RoleService(roles);
    }

    @Test
    void creaRolConPermisos() {
        Role role = service.create("  Asistente ", "Ayuda en el mostrador", Set.of(Permission.LOANS));

        assertEquals("Asistente", role.getName());
        assertTrue(role.has(Permission.LOANS));
        assertEquals(1, role.getPermissions().size());
    }

    @Test
    void rolSinPermisosSeRechaza() {
        assertThrows(BusinessRuleException.class, () -> service.create("Vacío", null, Set.of()));
    }

    @Test
    void nombreRepetidoSeRechazaSinImportarMayusculas() {
        assertThrows(BusinessRuleException.class,
                () -> service.create("administrador", null, Set.of(Permission.BOOKS)));
    }

    @Test
    void rolDeSistemaConservaNombreYPermisos() {
        service.update(admin.getId(), "Otro nombre", "Nueva descripción", Set.of(Permission.BOOKS));

        Role saved = roles.findById(admin.getId()).orElseThrow();
        assertEquals("Administrador", saved.getName());
        assertEquals("Nueva descripción", saved.getDescription());
        assertEquals(EnumSet.allOf(Permission.class), saved.getPermissions());
    }

    @Test
    void rolDeSistemaNoSePuedeEliminar() {
        assertThrows(BusinessRuleException.class, () -> service.delete(admin.getId()));
    }

    @Test
    void rolConUsuariosNoSePuedeEliminar() {
        Role role = service.create("Asistente", null, Set.of(Permission.LOANS));
        roles.countUsersWith(roleId -> roleId == role.getId() ? 2 : 0);

        assertThrows(BusinessRuleException.class, () -> service.delete(role.getId()));
    }

    @Test
    void rolSinUsuariosSeElimina() {
        Role role = service.create("Asistente", null, Set.of(Permission.LOANS));
        service.delete(role.getId());

        assertTrue(roles.findById(role.getId()).isEmpty());
    }

    @Test
    void editarCambiaNombreYPermisos() {
        Role role = service.create("Asistente", null, Set.of(Permission.LOANS));
        service.update(role.getId(), "Asistente de mostrador", null, Set.of(Permission.LOANS, Permission.MEMBERS));

        Role saved = roles.findById(role.getId()).orElseThrow();
        assertEquals("Asistente de mostrador", saved.getName());
        assertEquals(EnumSet.of(Permission.LOANS, Permission.MEMBERS), saved.getPermissions());
    }
}
