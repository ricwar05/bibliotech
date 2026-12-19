package pa.bibliotech.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

/** Íconos de línea dibujados en una cuadrícula de 24 x 24. El color se define en el CSS (clase "icon"). */
public final class Icons {
    public static final String HOME = "M3 11 L12 4 L21 11 M5 9.5 V20 H10 V14 H14 V20 H19 V9.5";
    public static final String BOOK = "M12 6 C10 4.5 7 4 3 4.5 V19 C7 18.5 10 19 12 20.5 "
            + "C14 19 17 18.5 21 19 V4.5 C17 4 14 4.5 12 6 Z M12 6 V20.5";
    public static final String MEMBERS = "M9 11 A3.5 3.5 0 1 1 9 4 A3.5 3.5 0 1 1 9 11 Z "
            + "M2.5 20 C2.5 16 5.5 13.5 9 13.5 C12.5 13.5 15.5 16 15.5 20 "
            + "M16 4.3 A3.5 3.5 0 0 1 16 11 M18 13.8 C20.3 14.6 21.5 17 21.5 20";
    public static final String LOANS = "M4 8 H18 M14 4 L18 8 L14 12 M20 16 H6 M10 12 L6 16 L10 20";
    public static final String REPORTS = "M4 20 H20 M7 20 V12 M12 20 V6 M17 20 V10";
    public static final String USER = "M12 12 A4 4 0 1 1 12 4 A4 4 0 1 1 12 12 Z "
            + "M4 21 C4 16.5 7.5 14 12 14 C16.5 14 20 16.5 20 21";
    public static final String SHIELD = "M12 3 L20 6 V11 C20 16 16.5 19.5 12 21 C7.5 19.5 4 16 4 11 V6 Z "
            + "M8.5 12 L11 14.5 L15.5 9.5";
    public static final String LOGOUT = "M15 4 H19 V20 H15 M10 8 L6 12 L10 16 M6 12 H16";
    public static final String SEARCH = "M10.5 17 A6.5 6.5 0 1 1 10.5 4 A6.5 6.5 0 1 1 10.5 17 Z M15.5 15.5 L20 20";
    public static final String PLUS = "M12 5 V19 M5 12 H19";

    private Icons() {
    }

    public static Node create(String path, double size) {
        SVGPath shape = new SVGPath();
        shape.setContent(path);
        shape.getStyleClass().add("icon");
        Group group = new Group(shape);
        group.getTransforms().add(new Scale(size / 24, size / 24, 0, 0));
        return new Group(group);
    }
}
