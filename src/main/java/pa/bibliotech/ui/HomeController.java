package pa.bibliotech.ui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pa.bibliotech.domain.Book;
import pa.bibliotech.domain.Loan;
import pa.bibliotech.domain.Member;
import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.User;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.service.BookService;
import pa.bibliotech.service.LoanService;
import pa.bibliotech.service.MemberService;

/** Pantalla de inicio: resumen de la biblioteca y accesos rápidos según los permisos del usuario. */
public class HomeController {
    private static final Locale ES_PA = Locale.forLanguageTag("es-PA");
    private static final DateTimeFormatter LONG_DATE =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES_PA);

    @FXML private Label lblGreeting;
    @FXML private Label lblDate;
    @FXML private Label lblTitles;
    @FXML private Label lblCopies;
    @FXML private Label lblAvailable;
    @FXML private Label lblAvailableDetail;
    @FXML private Label lblActive;
    @FXML private Label lblMembers;
    @FXML private Label lblOverdue;
    @FXML private Label lblOverdueDetail;
    @FXML private VBox overdueCard;
    @FXML private HBox quickActions;
    @FXML private TableView<Loan> tblDue;
    @FXML private TableColumn<Loan, String> colBook;
    @FXML private TableColumn<Loan, String> colMember;
    @FXML private TableColumn<Loan, LocalDate> colDue;
    @FXML private TableColumn<Loan, Theme.Chip> colStatus;

    private final User user;
    private final BookService bookService;
    private final MemberService memberService;
    private final LoanService loanService;
    private final Consumer<Page> navigate;

    public HomeController(User user, BookService bookService, MemberService memberService,
            LoanService loanService, Consumer<Page> navigate) {
        this.user = user;
        this.bookService = bookService;
        this.memberService = memberService;
        this.loanService = loanService;
        this.navigate = navigate;
    }

    @FXML
    private void initialize() {
        LocalDate today = LocalDate.now();
        lblGreeting.setText(greeting() + ", " + firstName(user.getFullName()));
        String date = today.format(LONG_DATE);
        lblDate.setText(Character.toUpperCase(date.charAt(0)) + date.substring(1));
        addQuickActions();
        tblDue.setPlaceholder(new Label("No hay préstamos vencidos ni por vencer. ¡Todo al día!"));

        try {
            List<Book> books = bookService.listAll();
            List<Member> members = memberService.listAll();
            List<Loan> active = loanService.listActive();
            fillStats(books, members, active, today);
            fillDueTable(books, members, active, today);
        } catch (DataAccessException e) {
            lblTitles.setText("—");
            tblDue.setPlaceholder(new Label("No se pudieron cargar los datos. Revise la conexión."));
        }
    }

    private void fillStats(List<Book> books, List<Member> members, List<Loan> active, LocalDate today) {
        int copies = books.stream().mapToInt(Book::getTotalCopies).sum();
        int available = books.stream().mapToInt(Book::getAvailableCopies).sum();
        long overdue = active.stream().filter(l -> l.isOverdue(today)).count();
        long activeMembers = members.stream().filter(Member::isActive).count();

        lblTitles.setText(String.valueOf(books.size()));
        lblCopies.setText(copies + " ejemplares en total");
        lblAvailable.setText(String.valueOf(available));
        lblAvailableDetail.setText(copies == 0 ? "Sin ejemplares registrados"
                : Math.round(available * 100.0 / copies) + "% del total está en estante");
        lblActive.setText(String.valueOf(active.size()));
        lblMembers.setText(activeMembers + " socios activos");
        lblOverdue.setText(String.valueOf(overdue));
        lblOverdueDetail.setText(overdue == 0 ? "Ninguno, ¡excelente!" : "Requieren seguimiento");
        if (overdue > 0) {
            overdueCard.getStyleClass().add("stat-card-danger");
        }
    }

    private void fillDueTable(List<Book> books, List<Member> members, List<Loan> active, LocalDate today) {
        Map<Long, String> titles = books.stream().collect(Collectors.toMap(Book::getId, Book::getTitle));
        Map<Long, String> names = members.stream().collect(Collectors.toMap(Member::getId, Member::getFullName));
        Function<Loan, LoanStatus> status = loan -> LoanStatus.of(loan, today);

        colBook.setCellValueFactory(c -> new SimpleStringProperty(titles.get(c.getValue().getBookId())));
        colMember.setCellValueFactory(c -> new SimpleStringProperty(names.get(c.getValue().getMemberId())));
        colDue.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDueDate()));
        colStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(status.apply(c.getValue()).chip()));
        colStatus.setCellFactory(column -> Theme.chipCell());

        tblDue.setItems(FXCollections.observableArrayList(active.stream()
                .filter(loan -> !"ok".equals(status.apply(loan).variant()))
                .sorted(Comparator.comparing(Loan::getDueDate))
                .toList()));
    }

    private void addQuickActions() {
        if (user.hasPermission(Permission.LOANS)) {
            quickActions.getChildren().add(action("Nuevo préstamo", Icons.LOANS, Page.LOANS, true));
        }
        if (user.hasPermission(Permission.BOOKS)) {
            quickActions.getChildren().add(action("Registrar libro", Icons.PLUS, Page.BOOKS, false));
        }
        if (user.hasPermission(Permission.MEMBERS)) {
            quickActions.getChildren().add(action("Registrar socio", Icons.PLUS, Page.MEMBERS, false));
        }
        if (user.hasPermission(Permission.REPORTS)) {
            quickActions.getChildren().add(action("Ver reportes", Icons.REPORTS, Page.REPORTS, false));
        }
    }

    private Button action(String text, String icon, Page page, boolean primary) {
        Button button = new Button(text, Icons.create(icon, 16));
        button.getStyleClass().addAll("quick-action", primary ? "button-primary" : "button-outline");
        button.setOnAction(event -> navigate.accept(page));
        return button;
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) {
            return "Buenos días";
        }
        return hour < 19 ? "Buenas tardes" : "Buenas noches";
    }

    private static String firstName(String fullName) {
        return fullName == null || fullName.isBlank() ? "" : fullName.trim().split("\\s+")[0];
    }
}
