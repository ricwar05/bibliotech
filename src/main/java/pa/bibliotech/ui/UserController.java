package pa.bibliotech.ui;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import pa.bibliotech.domain.Role;
import pa.bibliotech.domain.User;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.exception.DomainException;
import pa.bibliotech.service.UserService;

public class UserController {
    @FXML private TableView<User> tblUsers;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colName;
    @FXML private TableColumn<User, String> colRole;
    @FXML private TableColumn<User, Theme.Chip> colStatus;
    @FXML private TextField txtSearch;
    @FXML private Label lblFormTitle;
    @FXML private TextField txtUsername;
    @FXML private TextField txtFullName;
    @FXML private ComboBox<Role> cmbRole;
    @FXML private Label lblRoleHint;
    @FXML private Label lblPassword;
    @FXML private PasswordField txtPassword;
    @FXML private PasswordField txtConfirm;
    @FXML private CheckBox chkActive;
    @FXML private Label lblMessage;

    private final UserService userService;
    private final User currentUser;
    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final FilteredList<User> filtered = new FilteredList<>(users, u -> true);

    public UserController(UserService userService, User currentUser) {
        this.userService = userService;
        this.currentUser = currentUser;
    }

    @FXML
    private void initialize() {
        colUsername.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colRole.setCellValueFactory(c -> new SimpleStringProperty(roleName(c.getValue())));
        colStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().isActive()
                ? new Theme.Chip("Activo", "ok") : new Theme.Chip("Inactivo", "muted")));
        colStatus.setCellFactory(column -> Theme.chipCell());
        tblUsers.setItems(filtered);
        tblUsers.setPlaceholder(new Label("No hay usuarios que coincidan con la búsqueda"));

        txtSearch.textProperty().addListener((obs, old, text) -> {
            String needle = text == null ? "" : text.trim().toLowerCase();
            filtered.setPredicate(u -> needle.isEmpty()
                    || u.getUsername().toLowerCase().contains(needle)
                    || u.getFullName().toLowerCase().contains(needle)
                    || roleName(u).toLowerCase().contains(needle));
        });
        cmbRole.valueProperty().addListener((obs, old, role) -> lblRoleHint.setText(
                role == null ? "" : "Puede usar: " + role.permissionSummary()));
        tblUsers.getSelectionModel().selectedItemProperty().addListener((obs, old, user) -> fillForm(user));
        run(this::refresh);
    }

    @FXML
    private void onNew() {
        tblUsers.getSelectionModel().clearSelection();
        clearForm();
        txtUsername.requestFocus();
    }

    @FXML
    private void onSave() {
        Role role = cmbRole.getValue();
        if (role == null) {
            showError("Elija un rol");
            return;
        }
        User selected = tblUsers.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                User created = userService.create(txtUsername.getText(), txtFullName.getText(),
                        txtPassword.getText(), txtConfirm.getText(), role.getId());
                refresh();
                showOk("Usuario " + created.getUsername() + " creado. Ya puede iniciar sesión.");
            } else {
                // Primero la contraseña: es lo que más suele fallar la validación.
                boolean passwordChanged = !txtPassword.getText().isEmpty();
                if (passwordChanged) {
                    userService.changePassword(selected.getId(), txtPassword.getText(), txtConfirm.getText());
                }
                userService.update(selected.getId(), txtFullName.getText(), role.getId(),
                        chkActive.isSelected(), currentUser.getId());
                refresh();
                showOk(passwordChanged ? "Usuario y contraseña actualizados" : "Usuario actualizado");
            }
        });
    }

    private void refresh() {
        cmbRole.setItems(FXCollections.observableArrayList(userService.listRoles()));
        users.setAll(userService.listAll());
        clearForm();
    }

    private void fillForm(User user) {
        if (user == null) {
            clearForm();
            return;
        }
        lblFormTitle.setText("Editar usuario");
        txtUsername.setText(user.getUsername());
        txtUsername.setDisable(true);
        txtFullName.setText(user.getFullName());
        cmbRole.getItems().stream()
                .filter(r -> user.getRole() != null && r.getId() == user.getRole().getId())
                .findFirst().ifPresent(cmbRole::setValue);
        chkActive.setSelected(user.isActive());
        chkActive.setDisable(user.getId() == currentUser.getId());
        lblPassword.setText("Nueva contraseña (déjela vacía para no cambiarla)");
        txtPassword.clear();
        txtConfirm.clear();
    }

    private void clearForm() {
        lblFormTitle.setText("Nuevo usuario");
        txtUsername.clear();
        txtUsername.setDisable(false);
        txtFullName.clear();
        cmbRole.setValue(null);
        chkActive.setSelected(true);
        chkActive.setDisable(true);
        lblPassword.setText("Contraseña");
        txtPassword.clear();
        txtConfirm.clear();
    }

    private static String roleName(User user) {
        return user.getRole() == null ? "" : user.getRole().getName();
    }

    private void run(Runnable action) {
        lblMessage.setText("");
        try {
            action.run();
        } catch (DataAccessException e) {
            showError("Error con la base de datos. Intente de nuevo.");
        } catch (DomainException e) {
            showError(e.getMessage());
        }
    }

    private void showOk(String text) {
        Theme.showOk(lblMessage, text);
    }

    private void showError(String text) {
        Theme.showError(lblMessage, text);
    }
}
