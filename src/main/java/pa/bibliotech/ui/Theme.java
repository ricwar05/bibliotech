package pa.bibliotech.ui;

import java.util.Objects;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

/**
 * Tema visual de la aplicación (verde oliva y café chocolate).
 * Centraliza la hoja de estilos para que todas las escenas y diálogos se vean igual.
 */
public final class Theme {
    private static final String STYLESHEET = Objects.requireNonNull(
            Theme.class.getResource("/pa/bibliotech/ui/bibliotech.css"),
            "No se encontró bibliotech.css").toExternalForm();
    private static final String MESSAGE_OK = "message-ok";
    private static final String MESSAGE_ERROR = "message-error";

    private Theme() {
    }

    public static Scene scene(Parent root) {
        Scene scene = new Scene(root);
        scene.getStylesheets().add(STYLESHEET);
        return scene;
    }

    public static Scene scene(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(STYLESHEET);
        return scene;
    }

    public static <T extends Dialog<?>> T style(T dialog) {
        dialog.getDialogPane().getStylesheets().add(STYLESHEET);
        return dialog;
    }

    public static void showOk(Label label, String text) {
        label.getStyleClass().removeAll(MESSAGE_OK, MESSAGE_ERROR);
        label.getStyleClass().add(MESSAGE_OK);
        label.setText(text);
    }

    public static void showError(Label label, String text) {
        label.getStyleClass().removeAll(MESSAGE_OK, MESSAGE_ERROR);
        label.getStyleClass().add(MESSAGE_ERROR);
        label.setText(text);
    }

    /** Etiqueta de color para estados. variant: ok, warn, danger o muted. */
    public record Chip(String text, String variant) {
    }

    public static Label chip(String text, String variant) {
        Label label = new Label(text);
        label.getStyleClass().addAll("chip", "chip-" + variant);
        return label;
    }

    public static <S> TableCell<S, Chip> chipCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(Chip item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : chip(item.text(), item.variant()));
            }
        };
    }
}
