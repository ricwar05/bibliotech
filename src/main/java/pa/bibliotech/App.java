package pa.bibliotech;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Callback;
import pa.bibliotech.config.DatabaseConnection;
import pa.bibliotech.domain.User;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.repository.jdbc.JdbcBookRepository;
import pa.bibliotech.repository.jdbc.JdbcLoanRepository;
import pa.bibliotech.repository.jdbc.JdbcMemberRepository;
import pa.bibliotech.repository.jdbc.JdbcReportRepository;
import pa.bibliotech.repository.jdbc.JdbcRoleRepository;
import pa.bibliotech.repository.jdbc.JdbcUserRepository;
import pa.bibliotech.service.AuthService;
import pa.bibliotech.service.BookService;
import pa.bibliotech.service.LoanService;
import pa.bibliotech.service.MemberService;
import pa.bibliotech.service.ReportService;
import pa.bibliotech.service.RoleService;
import pa.bibliotech.service.UserService;
import pa.bibliotech.strategy.CappedFineStrategy;
import pa.bibliotech.strategy.FineStrategy;
import pa.bibliotech.ui.BookController;
import pa.bibliotech.ui.HomeController;
import pa.bibliotech.ui.LoanController;
import pa.bibliotech.ui.LoginController;
import pa.bibliotech.ui.Logo;
import pa.bibliotech.ui.MemberController;
import pa.bibliotech.ui.Page;
import pa.bibliotech.ui.ReportController;
import pa.bibliotech.ui.RoleController;
import pa.bibliotech.ui.ShellController;
import pa.bibliotech.ui.Theme;
import pa.bibliotech.ui.UserController;

public class App extends Application {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());
    private static final FineStrategy FINE_STRATEGY =
            new CappedFineStrategy(new BigDecimal("0.50"), new BigDecimal("10.00"));
    private static final String APP_TITLE = "BiblioTech Panamá";
    private static final String OFFLINE_MESSAGE =
            "No hay conexión con el servidor. Revise su conexión a internet e intente de nuevo.";

    private Stage stage;
    /**
     * Una sola escena para toda la aplicación: al navegar solo se cambia su contenido,
     * así la ventana conserva el tamaño (o el maximizado) que eligió el usuario.
     */
    private Scene scene;
    private User currentUser;
    private ShellController shell;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        scene = Theme.scene(new StackPane(), 1240, 780);
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        stage.setTitle(APP_TITLE);
        loadWindowIcon();
        showLoginView();
        stage.show();
    }

    private void loadWindowIcon() {
        try (InputStream icon = getClass().getResourceAsStream("/pa/bibliotech/ui/logo.png")) {
            if (icon != null) {
                stage.getIcons().add(new Image(icon));
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "No se pudo cargar el ícono de la ventana", e);
        }
    }

    private Connection connection() {
        return DatabaseConnection.getInstance().getConnection();
    }

    private void showLoginView() {
        try {
            AuthService authService = new AuthService(new JdbcUserRepository(connection()));
            scene.setRoot(load("login.fxml",
                    type -> new LoginController(authService, this::onLogin, this::showOfflineView)));
            stage.setTitle(APP_TITLE + " · Iniciar sesión");
        } catch (DataAccessException | IllegalStateException e) {
            showOfflineView();
        }
    }

    private void showOfflineView() {
        Label title = new Label("Sin conexión");
        title.getStyleClass().add("app-title");
        Label message = new Label(OFFLINE_MESSAGE);
        message.setWrapText(true);
        message.getStyleClass().add("app-subtitle");
        Button retry = new Button("Reintentar");
        retry.getStyleClass().add("button-primary");
        retry.setOnAction(event -> showLoginView());
        VBox card = new VBox(14, new Logo(64), title, message, retry);
        card.getStyleClass().add("login-card");
        card.setAlignment(Pos.CENTER);
        card.setMaxSize(380, Region.USE_PREF_SIZE);
        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-root");
        root.setPadding(new Insets(24));
        scene.setRoot(root);
        stage.setTitle(APP_TITLE + " · Sin conexión");
    }

    private void showConnectionError() {
        Alert alert = Theme.style(new Alert(Alert.AlertType.ERROR));
        alert.setTitle("Sin conexión");
        alert.setHeaderText(null);
        alert.setContentText(OFFLINE_MESSAGE);
        alert.initOwner(stage);
        alert.showAndWait();
    }

    private void onLogin(User user) {
        currentUser = user;
        shell = new ShellController(user, this::navigate, this::logout);
        scene.setRoot(load("shell.fxml", type -> shell));
        navigate(Page.HOME);
    }

    private void navigate(Page page) {
        if (page.getPermission() != null && !currentUser.hasPermission(page.getPermission())) {
            return;
        }
        try {
            shell.show(page, loadPage(page));
            stage.setTitle(APP_TITLE + " · " + page.getTitle());
        } catch (DataAccessException e) {
            showConnectionError();
        }
    }

    private Parent loadPage(Page page) {
        Connection connection = connection();
        return switch (page) {
            case HOME -> load("home.fxml", type -> new HomeController(currentUser,
                    new BookService(new JdbcBookRepository(connection)),
                    new MemberService(new JdbcMemberRepository(connection)),
                    loanService(connection), this::navigate));
            case BOOKS -> load("book.fxml",
                    type -> new BookController(new BookService(new JdbcBookRepository(connection))));
            case MEMBERS -> load("member.fxml",
                    type -> new MemberController(new MemberService(new JdbcMemberRepository(connection))));
            case LOANS -> load("loan.fxml", type -> new LoanController(loanService(connection),
                    new BookService(new JdbcBookRepository(connection)),
                    new MemberService(new JdbcMemberRepository(connection))));
            case REPORTS -> load("report.fxml",
                    type -> new ReportController(new ReportService(new JdbcReportRepository(connection))));
            case USERS -> load("users.fxml", type -> new UserController(
                    new UserService(new JdbcUserRepository(connection), new JdbcRoleRepository(connection)),
                    currentUser));
            case ROLES -> load("roles.fxml",
                    type -> new RoleController(new RoleService(new JdbcRoleRepository(connection))));
        };
    }

    private static LoanService loanService(Connection connection) {
        return new LoanService(new JdbcLoanRepository(connection), new JdbcBookRepository(connection),
                new JdbcMemberRepository(connection), FINE_STRATEGY, connection);
    }

    private Parent load(String fxml, Callback<Class<?>, Object> controllerFactory) {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/pa/bibliotech/ui/" + fxml));
        loader.setControllerFactory(controllerFactory);
        try {
            return loader.load();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "No se pudo abrir " + fxml, e);
            throw new IllegalStateException("No se pudo abrir la pantalla " + fxml, e);
        }
    }

    private void logout() {
        currentUser = null;
        shell = null;
        showLoginView();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
