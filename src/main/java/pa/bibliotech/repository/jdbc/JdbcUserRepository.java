package pa.bibliotech.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import pa.bibliotech.domain.Role;
import pa.bibliotech.domain.User;
import pa.bibliotech.exception.BusinessRuleException;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.exception.EntityNotFoundException;
import pa.bibliotech.repository.RoleRepository;
import pa.bibliotech.repository.UserRepository;

public class JdbcUserRepository implements UserRepository {
    private static final Logger LOGGER = Logger.getLogger(JdbcUserRepository.class.getName());
    private static final String COLUMNS = "id, username, password_hash, full_name, role_id, active";
    private final Connection connection;
    private final RoleRepository roleRepository;

    public JdbcUserRepository(Connection connection) {
        this.connection = connection;
        this.roleRepository = new JdbcRoleRepository(connection);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return findOne("SELECT " + COLUMNS + " FROM app_users WHERE lower(username) = lower(?)",
                ps -> ps.setString(1, username), "buscar el usuario " + username);
    }

    @Override
    public Optional<User> findById(long id) {
        return findOne("SELECT " + COLUMNS + " FROM app_users WHERE id = ?",
                ps -> ps.setLong(1, id), "consultar el usuario " + id);
    }

    @Override
    public List<User> findAll() {
        Map<Long, Role> roles = roleRepository.findAll().stream()
                .collect(Collectors.toMap(Role::getId, Function.identity()));
        List<User> users = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT " + COLUMNS + " FROM app_users ORDER BY full_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(mapRow(rs, roles.get(rs.getLong("role_id"))));
            }
            return users;
        } catch (SQLException e) {
            throw translate(e, "listar los usuarios");
        }
    }

    @Override
    public User save(User user) {
        String sql = "INSERT INTO app_users (username, password_hash, full_name, role_id, active) "
                   + "VALUES (?, ?, ?, ?, ?) RETURNING id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getFullName());
            ps.setLong(4, user.getRole().getId());
            ps.setBoolean(5, user.isActive());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                user.setId(rs.getLong("id"));
                return user;
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new BusinessRuleException("Ya existe el usuario " + user.getUsername());
            }
            throw translate(e, "guardar el usuario " + user.getUsername());
        }
    }

    @Override
    public void update(User user) {
        String sql = "UPDATE app_users SET full_name = ?, role_id = ?, active = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setLong(2, user.getRole().getId());
            ps.setBoolean(3, user.isActive());
            ps.setLong(4, user.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("No existe el usuario con id " + user.getId());
            }
        } catch (SQLException e) {
            throw translate(e, "actualizar el usuario " + user.getUsername());
        }
    }

    @Override
    public void updatePassword(long userId, String passwordHash) {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE app_users SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("No existe el usuario con id " + userId);
            }
        } catch (SQLException e) {
            throw translate(e, "cambiar la contraseña del usuario " + userId);
        }
    }

    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<User> findOne(String sql, Binder binder, String action) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Role role = roleRepository.findById(rs.getLong("role_id")).orElse(null);
                return Optional.of(mapRow(rs, role));
            }
        } catch (SQLException e) {
            throw translate(e, action);
        }
    }

    private User mapRow(ResultSet rs, Role role) throws SQLException {
        return new User(rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("full_name"), role, rs.getBoolean("active"));
    }

    private RuntimeException translate(SQLException e, String action) {
        LOGGER.log(Level.SEVERE, "Error al " + action, e);
        return new DataAccessException("No se pudo " + action, e);
    }
}
