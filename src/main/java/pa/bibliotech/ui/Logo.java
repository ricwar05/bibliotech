package pa.bibliotech.ui;

import javafx.scene.Group;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

/**
 * Logo de BiblioTech: un pórtico con columnas y puerta en arco, inspirado en la entrada
 * de la Escuela Normal Juan Demóstenes Arosemena de Santiago de Veraguas, sobre un libro abierto.
 * Se dibuja con figuras vectoriales en una cuadrícula de 100 x 100 y se escala al tamaño pedido.
 * La misma figura está en docs/logo.svg.
 */
public class Logo extends Region {
    private static final Color OLIVE = Color.web("#556B2F");
    private static final Color CHOCOLATE = Color.web("#5C3A21");
    private static final Color CREAM = Color.web("#F6F1E7");

    public Logo(double size) {
        Group art = new Group();

        Circle background = new Circle(50, 50, 48, OLIVE);
        Circle ring = new Circle(50, 50, 43, Color.TRANSPARENT);
        ring.setStroke(CREAM);
        ring.setStrokeWidth(1.5);

        Polygon pediment = new Polygon(24, 35, 50, 20, 76, 35);
        pediment.setFill(CREAM);
        Circle oculus = new Circle(50, 29.5, 2.6, CHOCOLATE);
        Rectangle entablature = rect(24, 36.5, 52, 4.5);

        Rectangle column1 = rect(27, 43, 5, 19);
        Rectangle column2 = rect(36, 43, 5, 19);
        Rectangle column3 = rect(59, 43, 5, 19);
        Rectangle column4 = rect(68, 43, 5, 19);

        SVGPath door = new SVGPath();
        door.setContent("M44 62 V51 A6 6 0 0 1 56 51 V62 Z");
        door.setFill(CHOCOLATE);
        door.setStroke(CREAM);
        door.setStrokeWidth(1.5);

        Rectangle step = rect(22, 62, 56, 4);

        SVGPath book = new SVGPath();
        book.setContent("M50 74 C44 70 35 70 27 72 V82 C35 80 44 80 50 84 "
                + "C56 80 65 80 73 82 V72 C65 70 56 70 50 74 Z");
        book.setFill(CREAM);
        SVGPath spine = new SVGPath();
        spine.setContent("M50 74.5 V83.5");
        spine.setStroke(CHOCOLATE);
        spine.setStrokeWidth(1.5);

        art.getChildren().addAll(background, ring, pediment, oculus, entablature,
                column1, column2, column3, column4, door, step, book, spine);
        art.getTransforms().add(new Scale(size / 100, size / 100, 0, 0));
        getChildren().add(art);

        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
    }

    private static Rectangle rect(double x, double y, double width, double height) {
        return new Rectangle(x, y, width, height) {{ setFill(CREAM); }};
    }
}
