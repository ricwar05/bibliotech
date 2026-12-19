package pa.bibliotech.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import pa.bibliotech.domain.Loan;

public interface LoanRepository {
    Loan save(Loan loan);
    Optional<Loan> findById(long id);
    List<Loan> findAll();
    List<Loan> findActive();
    List<Loan> findOverdueByMember(long memberId, LocalDate today);

    /**
     * Guarda la fecha de devolución y la multa solo si el préstamo sigue pendiente.
     * @return false si el préstamo no existe o ya estaba devuelto
     */
    boolean markReturned(Loan loan);
}