package pa.bibliotech.report;

public enum ReportFormat {
    CSV("Archivo CSV", "csv"),
    PDF("Documento PDF", "pdf");

    private final String description;
    private final String extension;

    ReportFormat(String description, String extension) {
        this.description = description;
        this.extension = extension;
    }

    public String getDescription() {
        return description;
    }

    public String getExtension() {
        return extension;
    }
}
