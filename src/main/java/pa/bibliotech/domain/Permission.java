package pa.bibliotech.domain;

/** Módulos de la aplicación a los que un rol puede tener acceso. */
public enum Permission {
    BOOKS("Libros", "Registrar, editar y eliminar libros"),
    MEMBERS("Socios", "Registrar, editar y eliminar socios"),
    LOANS("Préstamos", "Prestar y recibir devoluciones"),
    REPORTS("Reportes", "Ver y exportar reportes"),
    USERS("Usuarios y roles", "Crear usuarios, roles y asignar permisos");

    private final String label;
    private final String description;

    Permission(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }
}
