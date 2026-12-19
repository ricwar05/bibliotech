package pa.bibliotech.report;

public class ReportExporterFactory {
    private ReportExporterFactory() {
    }

    public static ReportExporter create(ReportFormat format) {
        return create(format, "Reporte");
    }

    public static ReportExporter create(ReportFormat format, String title) {
        if (format == null) {
            throw new IllegalArgumentException("Debe indicar un formato de reporte");
        }
        return switch (format) {
            case CSV -> new CsvReportExporter();
            case PDF -> new PdfReportExporter(title);
        };
    }
}
