package pa.bibliotech.repository;

import java.util.List;
import java.util.Optional;

import pa.bibliotech.domain.User;

public interface UserRepository {
    Optional<User> findByUsername(String username);
    Optional<User> findById(long id);
    List<User> findAll();
    User save(User user);
    /** Actualiza nombre, rol y estado. La contraseña se cambia con {@link #updatePassword}. */
    void update(User user);
    void updatePassword(long userId, String passwordHash);
}
