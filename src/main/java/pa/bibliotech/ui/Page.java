package pa.bibliotech.ui;

import pa.bibliotech.domain.Permission;

/** Pantallas de la aplicación, en el orden en que aparecen en el menú lateral. */
public enum Page {
    HOME("Inicio", null, Icons.HOME),
    BOOKS("Libros", Permission.BOOKS, Icons.BOOK),
    MEMBERS("Socios", Permission.MEMBERS, Icons.MEMBERS),
    LOANS("Préstamos", Permission.LOANS, Icons.LOANS),
    REPORTS("Reportes", Permission.REPORTS, Icons.REPORTS),
    USERS("Usuarios", Permission.USERS, Icons.USER),
    ROLES("Roles y permisos", Permission.USERS, Icons.SHIELD);

    private final String title;
    private final Permission permission;
    private final String icon;

    Page(String title, Permission permission, String icon) {
        this.title = title;
        this.permission = permission;
        this.icon = icon;
    }

    public String getTitle() { return title; }
    public Permission getPermission() { return permission; }
    public String getIcon() { return icon; }
}
