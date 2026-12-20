package pa.bibliotech.ui;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import pa.bibliotech.domain.Permission;
import pa.bibliotech.domain.Role;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.exception.DomainException;
import pa.bibliotech.service.RoleService;

public class RoleController {
    @FXML private TableView<Role> tblRoles;
    @FXML private TableColumn<Role, String> colName;
    @FXML private TableColumn<Role, String> colDescription;
    @FXML private TableColumn<Role, String> colPermissions;
    @FXML private Label lblFormTitle;
    @FXML private TextField txtName;
    @FXML private TextArea txtDescription;
    @FXML private VBox permissionsBox;
    @FXML private Label lblSystemHint;
    @FXML private Button btnDelete;
    @FXML private Label lblMessage;

    private final RoleService roleService;
    private final Map<Permission, CheckBox> checks = new EnumMap<>(Permission.class);

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @FXML
    private void initialize() {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colDescription.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        colPermissions.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().permissionSummary()));

        for (Permission permission : Permission.values()) {
            CheckBox check = new CheckBox(permission.getLabel());
            Label detail = new Label(permission.getDescription());
            detail.getStyleClass().add("hint");
            VBox item = new VBox(1, check, detail);
            checks.put(permission, check);
            permissionsBox.getChildren().add(item);
        }
        tblRoles.getSelectionModel().selectedItemProperty().addListener((obs, old, role) -> fillForm(role));
        run(this::refresh);
    }

    @FXML
    private void onNew() {
        tblRoles.getSelectionModel().clearSelection();
        clearForm();
        txtName.requestFocus();
    }

    @FXML
    private void onSave() {
        Role selected = tblRoles.getSelectionModel().getSelectedItem();
        Set<Permission> permissions = EnumSet.noneOf(Permission.class);
        checks.forEach((permission, check) -> {
            if (check.isSelected()) {
                permissions.add(permission);
            }
        });
        run(() -> {
            if (selected == null) {
                Role role = roleService.create(txtName.getText(), txtDescription.getText(), permissions);
                refresh();
                showOk("Rol " + role.getName() + " creado. Ya puede asignarlo en Usuarios.");
            } else {
                roleService.update(selected.getId(), txtName.getText(), txtDescription.getText(), permissions);
                refresh();
                showOk("Rol actualizado. Los cambios aplican desde el próximo inicio de sesión.");
            }
        });
    }

    @FXML
    private void onDelete() {
        Role selected = tblRoles.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Seleccione un rol de la tabla");
            return;
        }
        Alert confirm = Theme.style(new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar el rol \"" + selected.getName() + "\"?", ButtonType.YES, ButtonType.NO));
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            run(() -> {
                roleService.delete(selected.getId());
                refresh();
                showOk("Rol eliminado");
            });
        }
    }

    private void refresh() {
        tblRoles.setItems(FXCollections.observableArrayList(roleService.listAll()));
        clearForm();
    }

    private void fillForm(Role role) {
        if (role == null) {
            clearForm();
            return;
        }
        boolean system = role.isSystemRole();
        lblFormTitle.setText("Editar rol");
        txtName.setText(role.getName());
        txtName.setDisable(system);
        txtDescription.setText(role.getDescription() == null ? "" : role.getDescription());
        checks.forEach((permission, check) -> {
            check.setSelected(role.has(permission));
            check.setDisable(system);
        });
        lblSystemHint.setVisible(system);
        lblSystemHint.setManaged(system);
        btnDelete.setDisable(system);
    }

    private void clearForm() {
        lblFormTitle.setText("Nuevo rol");
        txtName.clear();
        txtName.setDisable(false);
        txtDescription.clear();
        checks.values().forEach(check -> {
            check.setSelected(false);
            check.setDisable(false);
        });
        lblSystemHint.setVisible(false);
        lblSystemHint.setManaged(false);
        btnDelete.setDisable(true);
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
