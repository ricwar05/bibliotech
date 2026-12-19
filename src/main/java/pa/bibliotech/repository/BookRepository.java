package pa.bibliotech.repository;

import java.util.List;
import java.util.Optional;
import pa.bibliotech.domain.Book;


public interface BookRepository {
    Optional<Book> findById(long id);
    Optional<Book> findByIsbn(String isbn);
    List<Book> findAll();
    List<Book> search(String text);
    Book save(Book book);
    void update(Book book);

    /**
     * Resta un ejemplar disponible de forma atómica.
     * @return false si el libro no existe o no le quedan ejemplares
     */
    boolean decreaseAvailableCopies(long bookId);

    /**
     * Suma un ejemplar disponible de forma atómica.
     * @return false si el libro no existe o ya tiene todos sus ejemplares
     */
    boolean increaseAvailableCopies(long bookId);
    void deleteById(long id);
}