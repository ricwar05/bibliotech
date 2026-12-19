package pa.bibliotech.ui;

import java.util.Optional;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import pa.bibliotech.domain.User;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.service.AuthService;

public class LoginController {
    @FXML private StackPane logoHolder;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label lblError;

    private final AuthService authService;
    private final Consumer<User> onLoginSuccess;
    private final Runnable onConnectionError;

    public LoginController(AuthService authService, Consumer<User> onLoginSuccess, Runnable onConnectionError) {
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;
        this.onConnectionError = onConnectionError;
    }

    @FXML
    private void initialize() {
        logoHolder.getChildren().add(new Logo(76));
        usernameField.textProperty().addListener((obs, old, text) -> hideError());
        passwordField.textProperty().addListener((obs, old, text) -> hideError());
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        if (username.isBlank() || password.isEmpty()) {
            showError("Escriba su usuario y contraseña.");
            return;
        }
        try {
            Optional<User> user = authService.authenticate(username, password);
            if (user.isPresent()) {
                onLoginSuccess.accept(user.get());
            } else {
                passwordField.clear();
                passwordField.requestFocus();
                showError("Usuario o contraseña incorrectos.");
            }
        } catch (DataAccessException e) {
            onConnectionError.run();
        }
    }

    private void showError(String text) {
        lblError.setText(text);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }

    private void hideError() {
        lblError.setVisible(false);
        lblError.setManaged(false);
    }
}
