package pa.bibliotech.ui;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import pa.bibliotech.domain.Book;
import pa.bibliotech.exception.BusinessRuleException;
import pa.bibliotech.exception.DataAccessException;
import pa.bibliotech.exception.DomainException;
import pa.bibliotech.service.BookService;

public class BookController {
    @FXML
    private TableView<Book> tblBooks;
    @FXML
    private TableColumn<Book, String> colIsbn;
    @FXML
    private TableColumn<Book, String> colTitle;
    @FXML
    private TableColumn<Book, String> colAuthor;
    @FXML
    private TableColumn<Book, Integer> colYear;
    @FXML
    private TableColumn<Book, Integer> colTotal;
    @FXML
    private TableColumn<Book, Integer> colAvailable;
    @FXML
    private TextField txtSearch;
    @FXML
    private TextField txtIsbn;
    @FXML
    private TextField txtTitle;
    @FXML
    private TextField txtAuthor;
    @FXML
    private TextField txtYear;
    @FXML
    private TextField txtCopies;
    @FXML
    private Label lblMessage;

    private final BookService bookService;

    private final ObservableList<Book> books = FXCollections.observableArrayList();
    private final FilteredList<Book> filteredBooks = new FilteredList<>(books, book -> true);

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @FXML
    private void initialize() {
        colIsbn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIsbn()));
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colAuthor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAuthor()));
        colYear.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPublicationYear()));
        colTotal.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTotalCopies()));
        colAvailable.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getAvailableCopies()));
        colAvailable.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Integer available, boolean empty) {
                super.updateItem(available, empty);
                setText(null);
                setGraphic(empty || available == null ? null
                        : Theme.chip(available == 0 ? "Agotado" : available + " disp.",
                                available == 0 ? "danger" : "ok"));
            }
        });
        tblBooks.setPlaceholder(new Label("No hay libros que coincidan con la búsqueda"));

        tblBooks.setItems(filteredBooks);
        txtSearch.textProperty().addListener((obs, oldText, text) -> applyFilter());

        tblBooks.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldBook, book) -> fillForm(book));
        run(this::refresh);
    }

    @FXML
    private void onSearch() {
        applyFilter();
    }

    private void applyFilter() {
        String needle = txtSearch.getText() == null ? "" : txtSearch.getText().trim().toLowerCase();
        filteredBooks.setPredicate(book -> {
            if (needle.isEmpty()) {
                return true;
            }
            String title = book.getTitle() == null ? "" : book.getTitle().toLowerCase();
            String author = book.getAuthor() == null ? "" : book.getAuthor().toLowerCase();
            String isbn = book.getIsbn() == null ? "" : book.getIsbn().toLowerCase();
            return title.contains(needle) || author.contains(needle) || isbn.contains(needle);
        });
    }

    @FXML
    private void onNew() {
        tblBooks.getSelectionModel().clearSelection();
        clearForm();
    }

    @FXML
    private void onSave() {
        run(() -> {
            Book selected = tblBooks.getSelectionModel().getSelectedItem();
            int year = parseNumber(txtYear, "El año");
            int copies = parseNumber(txtCopies, "Los ejemplares");
            if (selected == null) {
                bookService.register(txtIsbn.getText(), txtTitle.getText(),
                        txtAuthor.getText(), year, copies);
                refresh();
                showOk("Libro registrado");
            } else {
                bookService.update(selected.getId(), txtTitle.getText(),
                        txtAuthor.getText(), year, copies);
                refresh();
                showOk("Libro actualizado");
            }
        });
    }

    @FXML
    private void onDelete() {
        Book selected = tblBooks.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Seleccione un libro de la tabla");
            return;
        }
        Alert confirm = Theme.style(new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar \"" + selected.getTitle() + "\"?", ButtonType.YES, ButtonType.NO));
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            run(() -> {
                bookService.delete(selected.getId());
                refresh();
                showOk("Libro eliminado");
            });
        }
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

    private void refresh() {
        books.setAll(bookService.listAll());
        clearForm();
    }

    private void fillForm(Book book) {
        if (book == null) {
            clearForm();
            return;
        }
        txtIsbn.setText(book.getIsbn());
        txtIsbn.setDisable(true);
        txtTitle.setText(book.getTitle());
        txtAuthor.setText(book.getAuthor());
        txtYear.setText(String.valueOf(book.getPublicationYear()));
        txtCopies.setText(String.valueOf(book.getTotalCopies()));
    }

    private void clearForm() {
        txtIsbn.clear();
        txtIsbn.setDisable(false);
        txtTitle.clear();
        txtAuthor.clear();
        txtYear.clear();
        txtCopies.clear();
    }

    private static int parseNumber(TextField field, String name) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException e) {
            throw new BusinessRuleException(name + " debe ser un número entero");
        }
    }

    private void showOk(String text) {
        Theme.showOk(lblMessage, text);
    }

    private void showError(String text) {
        Theme.showError(lblMessage, text);
    }
}