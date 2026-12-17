package pa.bibliotech.report;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReportExporterFactoryTest {

        @Test
        void creaElExportadorSegunElFormato() {
                assertInstanceOf(CsvReportExporter.class,
                                ReportExporterFactory.create(ReportFormat.CSV));
                assertInstanceOf(PdfReportExporter.class,
                                ReportExporterFactory.create(ReportFormat.PDF));
        }

        @Test
        void exportaCsvConPuntoYComa(@TempDir Path dir) throws Exception {
                Path file = dir.resolve("libros.csv");
                ReportExporterFactory.create(ReportFormat.CSV).export(
                                List.of(new String[] { "isbn", "titulo" }, new String[] { "9789962000011",
                                                "Ficciones" }),
                                file);
                assertEquals(List.of("\uFEFFisbn;titulo", "9789962000011;Ficciones"),
                                Files.readAllLines(file));
        }

        @Test
        void exportaPdfValido(@TempDir Path dir) throws Exception {
                Path file = dir.resolve("libros.pdf");
                ReportExporterFactory.create(ReportFormat.PDF, "Libros más prestados").export(
                                List.of(new String[] { "isbn", "titulo" }, new String[] { "9789962000011",
                                                "Cien años de soledad" }),
                                file);
                byte[] bytes = Files.readAllBytes(file);
                assertTrue(bytes.length > 500);
                assertEquals("%PDF", new String(bytes, 0, 4, StandardCharsets.US_ASCII));
        }

        @Test
        void nombreDeArchivoSegunElFormato() {
                assertEquals("prestamos-vencidos.pdf", ReportType.OVERDUE_LOANS.getFileName(ReportFormat.PDF));
                assertEquals("prestamos-vencidos.csv", ReportType.OVERDUE_LOANS.getFileName(ReportFormat.CSV));
        }
}