package pa.bibliotech.ui;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pa.bibliotech.domain.User;

/** Menú lateral fijo y área de contenido. Solo muestra las pantallas que el rol del usuario permite. */
public class ShellController {
    @FXML private HBox brandBox;
    @FXML private VBox navBox;
    @FXML private StackPane contentArea;
    @FXML private Label lblUserName;
    @FXML private Label lblUserRole;
    @FXML private Label lblAvatar;
    @FXML private Button btnLogout;

    private final User user;
    private final Consumer<Page> onNavigate;
    private final Runnable onLogout;
    private final Map<Page, Button> navButtons = new EnumMap<>(Page.class);

    public ShellController(User user, Consumer<Page> onNavigate, Runnable onLogout) {
        this.user = user;
        this.onNavigate = onNavigate;
        this.onLogout = onLogout;
    }

    @FXML
    private void initialize() {
        brandBox.getChildren().add(0, new Logo(42));
        for (Page page : Page.values()) {
            if (page.getPermission() != null && !user.hasPermission(page.getPermission())) {
                continue;
            }
            if (page == Page.USERS) {
                Label section = new Label("ADMINISTRACIÓN");
                section.getStyleClass().add("nav-section");
                navBox.getChildren().add(section);
            }
            Button button = new Button(page.getTitle(), Icons.create(page.getIcon(), 18));
            button.getStyleClass().add("nav-item");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> onNavigate.accept(page));
            navButtons.put(page, button);
            navBox.getChildren().add(button);
        }
        lblUserName.setText(user.getFullName());
        lblUserRole.setText(user.getRole() == null ? "" : user.getRole().getName());
        lblAvatar.setText(initials(user.getFullName()));
        btnLogout.setGraphic(Icons.create(Icons.LOGOUT, 16));
    }

    public void show(Page page, Parent content) {
        navButtons.forEach((p, button) -> button.getStyleClass().remove("active"));
        Button active = navButtons.get(page);
        if (active != null) {
            active.getStyleClass().add("active");
        }
        contentArea.getChildren().setAll(content);
    }

    @FXML
    private void onLogout() {
        onLogout.run();
    }

    private static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }
}
