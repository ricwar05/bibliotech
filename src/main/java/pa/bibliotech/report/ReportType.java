package pa.bibliotech.report;

public enum ReportType {
    TOP_BORROWED_BOOKS("Libros más prestados", "libros-mas-prestados"),
    OVERDUE_LOANS("Préstamos vencidos", "prestamos-vencidos"),
    MEMBER_FINES("Socios con multas", "socios-con-multas");

    private final String title;
    private final String baseFileName;

    ReportType(String title, String baseFileName) {
        this.title = title;
        this.baseFileName = baseFileName;
    }

    public String getTitle() {
        return title;
    }

    public String getFileName(ReportFormat format) {
        return baseFileName + "." + format.getExtension();
    }

    @Override
    public String toString() {
        return title;
    }
}
