package pa.bibliotech.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.Role;
import pa.bibliotech.exception.BusinessRuleException;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.exception.EntityNotFoundException;
import pa.bibliotech.repository.RoleRepository;

public class JdbcRoleRepository implements RoleRepository {
    private static final Logger LOGGER = Logger.getLogger(JdbcRoleRepository.class.getName());
    private static final String SELECT =
            "SELECT r.id, r.name, r.description, r.system_role, p.permission "
          + "FROM roles r LEFT JOIN role_permissions p ON p.role_id = r.id ";
    private final Connection connection;

    public JdbcRoleRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Role> findAll() {
        try (PreparedStatement ps = connection.prepareStatement(SELECT + "ORDER BY r.system_role DESC, r.name")) {
            return readAll(ps);
        } catch (SQLException e) {
            throw translate(e, "listar los roles");
        }
    }

    @Override
    public Optional<Role> findById(long id) {
        try (PreparedStatement ps = connection.prepareStatement(SELECT + "WHERE r.id = ?")) {
            ps.setLong(1, id);
            return readAll(ps).stream().findFirst();
        } catch (SQLException e) {
            throw translate(e, "consultar el rol " + id);
        }
    }

    @Override
    public Optional<Role> findByName(String name) {
        try (PreparedStatement ps = connection.prepareStatement(SELECT + "WHERE lower(r.name) = lower(?)")) {
            ps.setString(1, name);
            return readAll(ps).stream().findFirst();
        } catch (SQLException e) {
            throw translate(e, "buscar el rol " + name);
        }
    }

    @Override
    public Role save(Role role) {
        String sql = "INSERT INTO roles (name, description) VALUES (?, ?) RETURNING id";
        inTransaction(() -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, role.getName());
                ps.setString(2, role.getDescription());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    role.setId(rs.getLong("id"));
                }
            }
            insertPermissions(role);
        }, "guardar el rol " + role.getName());
        return role;
    }

    @Override
    public void update(Role role) {
        inTransaction(() -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE roles SET name = ?, description = ? WHERE id = ?")) {
                ps.setString(1, role.getName());
                ps.setString(2, role.getDescription());
                ps.setLong(3, role.getId());
                if (ps.executeUpdate() == 0) {
                    throw new EntityNotFoundException("No existe el rol con id " + role.getId());
                }
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "DELETE FROM role_permissions WHERE role_id = ?")) {
                ps.setLong(1, role.getId());
                ps.executeUpdate();
            }
            insertPermissions(role);
        }, "actualizar el rol " + role.getName());
    }

    @Override
    public void deleteById(long id) {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM roles WHERE id = ?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("No existe el rol con id " + id);
            }
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new BusinessRuleException("No se puede eliminar: hay usuarios con este rol");
            }
            throw translate(e, "eliminar el rol " + id);
        }
    }

    @Override
    public int countUsers(long roleId) {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT count(*) FROM app_users WHERE role_id = ?")) {
            ps.setLong(1, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw translate(e, "contar los usuarios del rol " + roleId);
        }
    }

    private void insertPermissions(Role role) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO role_permissions (role_id, permission) VALUES (?, ?)")) {
            for (Permission permission : role.getPermissions()) {
                ps.setLong(1, role.getId());
                ps.setString(2, permission.name());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Une las filas rol + permiso (una por permiso) en objetos Role. */
    private List<Role> readAll(PreparedStatement ps) throws SQLException {
        Map<Long, Object[]> rows = new LinkedHashMap<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id");
                Object[] row = rows.computeIfAbsent(id, key -> new Object[4]);
                if (row[0] == null) {
                    row[0] = rs.getString("name");
                    row[1] = rs.getString("description");
                    row[2] = rs.getBoolean("system_role");
                    row[3] = EnumSet.noneOf(Permission.class);
                }
                String permission = rs.getString("permission");
                if (permission != null) {
                    @SuppressWarnings("unchecked")
                    EnumSet<Permission> set = (EnumSet<Permission>) row[3];
                    set.add(Permission.valueOf(permission));
                }
            }
        }
        List<Role> result = new ArrayList<>();
        for (Map.Entry<Long, Object[]> entry : rows.entrySet()) {
            Object[] row = entry.getValue();
            @SuppressWarnings("unchecked")
            EnumSet<Permission> permissions = (EnumSet<Permission>) row[3];
            result.add(new Role(entry.getKey(), (String) row[0], (String) row[1], (Boolean) row[2], permissions));
        }
        return result;
    }

    private interface SqlWork {
        void run() throws SQLException;
    }

    private void inTransaction(SqlWork work, String action) {
        try {
            connection.setAutoCommit(false);
            work.run();
            connection.commit();
        } catch (SQLException e) {
            rollbackQuietly();
            if ("23505".equals(e.getSQLState())) {
                throw new BusinessRuleException("Ya existe un rol con ese nombre");
            }
            throw translate(e, action);
        } catch (RuntimeException e) {
            rollbackQuietly();
            throw e;
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "No se pudo restaurar el autoCommit", e);
            }
        }
    }

    private void rollbackQuietly() {
        try {
            connection.rollback();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo deshacer la transacción", e);
        }
    }

    private RuntimeException translate(SQLException e, String action) {
        LOGGER.log(Level.SEVERE, "Error al " + action, e);
        return new DataAccessException("No se pudo " + action, e);
    }
}
