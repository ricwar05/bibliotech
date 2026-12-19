package pa.bibliotech.service;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pa.bibliotech.domain.Book;
import pa.bibliotech.domain.Loan;
import pa.bibliotech.domain.Member;
import pa.bibliotech.exception.BusinessRuleException;
import pa.bibliotech.exception.EntityNotFoundException;
import pa.bibliotech.repository.BookRepository;
import pa.bibliotech.repository.LoanRepository;
import pa.bibliotech.repository.MemberRepository;
import pa.bibliotech.strategy.CappedFineStrategy;

class LoanServiceTest {
    private static final long BOOK_ID = 1;
    private static final long ACTIVE_MEMBER = 10;
    private static final long INACTIVE_MEMBER = 11;

    private FakeBookRepository books;
    private FakeLoanRepository loans;
    private FakeMemberRepository members;
    private List<String> transactionCalls;
    private LoanService service;

    @BeforeEach
    void setUp() {
        books = new FakeBookRepository();
        loans = new FakeLoanRepository();
        members = new FakeMemberRepository();
        transactionCalls = new ArrayList<>();
        books.put(new Book(BOOK_ID, "9789962000011", "Ficciones", "Borges", 1944, 2, 2));
        members.put(new Member(ACTIVE_MEMBER, "8-111-111", "Ana Pérez", null, null, true));
        members.put(new Member(INACTIVE_MEMBER, "8-222-222", "Luis Gómez", null, null, false));
        service = new LoanService(loans, books, members,
                new CappedFineStrategy(new BigDecimal("0.50"), new BigDecimal("10.00")),
                recordingConnection(transactionCalls));
    }

    @Test
    void prestamoRestaUnEjemplarYConfirmaLaTransaccion() {
        Loan loan = service.registerLoan(BOOK_ID, ACTIVE_MEMBER);

        assertEquals(1, books.availableCopies(BOOK_ID));
        assertEquals(LocalDate.now().plusDays(14), loan.getDueDate());
        assertTrue(transactionCalls.contains("commit"));
        assertFalse(transactionCalls.contains("rollback"));
    }

    @Test
    void socioInactivoNoPuedePedirPrestado() {
        assertThrows(BusinessRuleException.class, () -> service.registerLoan(BOOK_ID, INACTIVE_MEMBER));
        assertEquals(2, books.availableCopies(BOOK_ID));
    }

    @Test
    void socioConPrestamoVencidoNoPuedePedirPrestado() {
        LocalDate longAgo = LocalDate.now().minusDays(30);
        loans.save(new Loan(0, BOOK_ID, ACTIVE_MEMBER, longAgo, longAgo.plusDays(14), null, BigDecimal.ZERO));

        assertThrows(BusinessRuleException.class, () -> service.registerLoan(BOOK_ID, ACTIVE_MEMBER));
    }

    @Test
    void libroInexistenteSeRechaza() {
        assertThrows(EntityNotFoundException.class, () -> service.registerLoan(99, ACTIVE_MEMBER));
    }

    @Test
    void libroSinEjemplaresSeRechaza() {
        service.registerLoan(BOOK_ID, ACTIVE_MEMBER);
        service.registerLoan(BOOK_ID, ACTIVE_MEMBER);

        assertThrows(BusinessRuleException.class, () -> service.registerLoan(BOOK_ID, ACTIVE_MEMBER));
        assertEquals(0, books.availableCopies(BOOK_ID));
    }

    @Test
    void siOtroUsuarioTomaElUltimoEjemplarSeDeshaceLaTransaccion() {
        books.put(new Book(BOOK_ID, "9789962000011", "Ficciones", "Borges", 1944, 1, 1));
        books.simulateConcurrentLoan = true;

        assertThrows(BusinessRuleException.class, () -> service.registerLoan(BOOK_ID, ACTIVE_MEMBER));
        assertTrue(transactionCalls.contains("rollback"));
        assertEquals(0, books.availableCopies(BOOK_ID));
        assertTrue(loans.findAll().isEmpty());
    }

    @Test
    void devolucionATiempoNoTieneMultaYSumaElEjemplar() {
        Loan loan = service.registerLoan(BOOK_ID, ACTIVE_MEMBER);

        BigDecimal fine = service.returnLoan(loan.getId(), loan.getDueDate());

        assertEquals(0, fine.compareTo(BigDecimal.ZERO));
        assertEquals(2, books.availableCopies(BOOK_ID));
    }

    @Test
    void devolucionConTresDiasDeRetrasoCobraUnBalboaConCincuenta() {
        Loan loan = service.registerLoan(BOOK_ID, ACTIVE_MEMBER);

        BigDecimal fine = service.returnLoan(loan.getId(), loan.getDueDate().plusDays(3));

        assertEquals(0, fine.compareTo(new BigDecimal("1.50")));
        assertEquals(0, loans.findById(loan.getId()).orElseThrow().getFineAmount().compareTo(fine));
    }

    @Test
    void devolverDosVecesSeRechaza() {
        Loan loan = service.registerLoan(BOOK_ID, ACTIVE_MEMBER);
        service.returnLoan(loan.getId(), loan.getDueDate());

        assertThrows(BusinessRuleException.class, () -> service.returnLoan(loan.getId(), loan.getDueDate()));
        assertEquals(2, books.availableCopies(BOOK_ID));
    }

    private static Connection recordingConnection(List<String> calls) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class }, (proxy, method, args) -> {
                    calls.add(method.getName());
                    return null;
                });
    }

    /** Guarda copias, como haría la base de datos, para que el servicio no modifique el estado directamente. */
    private static class FakeBookRepository implements BookRepository {
        private final Map<Long, Book> books = new HashMap<>();
        private boolean simulateConcurrentLoan;

        void put(Book book) {
            books.put(book.getId(), copy(book));
        }

        int availableCopies(long id) {
            return books.get(id).getAvailableCopies();
        }

        private static Book copy(Book b) {
            return new Book(b.getId(), b.getIsbn(), b.getTitle(), b.getAuthor(), b.getPublicationYear(),
                    b.getTotalCopies(), b.getAvailableCopies());
        }

        @Override
        public Optional<Book> findById(long id) {
            return Optional.ofNullable(books.get(id)).map(FakeBookRepository::copy);
        }

        @Override
        public Optional<Book> findByIsbn(String isbn) {
            return books.values().stream().filter(b -> b.getIsbn().equals(isbn)).findFirst();
        }

        @Override
        public List<Book> findAll() {
            return new ArrayList<>(books.values());
        }

        @Override
        public List<Book> search(String text) {
            return findAll();
        }

        @Override
        public Book save(Book book) {
            put(book);
            return book;
        }

        @Override
        public void update(Book book) {
            put(book);
        }

        @Override
        public boolean decreaseAvailableCopies(long bookId) {
            Book book = books.get(bookId);
            if (simulateConcurrentLoan) {
                // Otro bibliotecario presta el último ejemplar justo antes.
                book.decreaseAvailableCopies();
                simulateConcurrentLoan = false;
            }
            if (book == null || !book.isAvailable()) {
                return false;
            }
            book.decreaseAvailableCopies();
            return true;
        }

        @Override
        public boolean increaseAvailableCopies(long bookId) {
            Book book = books.get(bookId);
            if (book == null || book.getAvailableCopies() >= book.getTotalCopies()) {
                return false;
            }
            book.increaseAvailableCopies();
            return true;
        }

        @Override
        public void deleteById(long id) {
            books.remove(id);
        }
    }

    private static class FakeLoanRepository implements LoanRepository {
        private final Map<Long, Loan> loans = new HashMap<>();
        private long nextId = 1;

        private static Loan copy(Loan l) {
            return new Loan(l.getId(), l.getBookId(), l.getMemberId(), l.getLoanDate(), l.getDueDate(),
                    l.getReturnDate(), l.getFineAmount());
        }

        @Override
        public Loan save(Loan loan) {
            loan.setId(nextId++);
            loans.put(loan.getId(), copy(loan));
            return loan;
        }

        @Override
        public Optional<Loan> findById(long id) {
            return Optional.ofNullable(loans.get(id)).map(FakeLoanRepository::copy);
        }

        @Override
        public List<Loan> findAll() {
            return new ArrayList<>(loans.values());
        }

        @Override
        public List<Loan> findActive() {
            return loans.values().stream().filter(l -> !l.isReturned()).toList();
        }

        @Override
        public List<Loan> findOverdueByMember(long memberId, LocalDate today) {
            return loans.values().stream()
                    .filter(l -> l.getMemberId() == memberId && l.isOverdue(today))
                    .toList();
        }

        @Override
        public boolean markReturned(Loan loan) {
            Loan stored = loans.get(loan.getId());
            if (stored == null || stored.isReturned()) {
                return false;
            }
            loans.put(loan.getId(), copy(loan));
            return true;
        }
    }

    private static class FakeMemberRepository implements MemberRepository {
        private final Map<Long, Member> members = new HashMap<>();

        void put(Member member) {
            members.put(member.getId(), member);
        }

        @Override
        public Optional<Member> findById(long id) {
            return Optional.ofNullable(members.get(id));
        }

        @Override
        public Optional<Member> findByDocumentId(String documentId) {
            return members.values().stream().filter(m -> m.getDocumentId().equals(documentId)).findFirst();
        }

        @Override
        public List<Member> findAll() {
            return new ArrayList<>(members.values());
        }

        @Override
        public List<Member> search(String text) {
            return findAll();
        }

        @Override
        public Member save(Member member) {
            put(member);
            return member;
        }

        @Override
        public void update(Member member) {
            put(member);
        }

        @Override
        public void deleteById(long id) {
            members.remove(id);
        }

        @Override
        public int countActiveLoans(long memberId) {
            return 0;
        }
    }
}
