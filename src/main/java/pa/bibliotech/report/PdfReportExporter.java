package pa.bibliotech.report;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Exporta un reporte a PDF: la primera fila son los encabezados y el resto los datos.
 * Usa los colores de la aplicación (café chocolate y verde oliva).
 */
public class PdfReportExporter implements ReportExporter {
    private static final Color CHOCOLATE = new Color(0x5C, 0x3A, 0x21);
    private static final Color OLIVE = new Color(0x55, 0x6B, 0x2F);
    private static final Color CREAM = new Color(0xF6, 0xF1, 0xE7);
    private static final Color STRIPE = new Color(0xF8, 0xF4, 0xEC);
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String title;

    public PdfReportExporter() {
        this("Reporte");
    }

    public PdfReportExporter(String title) {
        this.title = title;
    }

    @Override
    public void export(List<String[]> rows, Path destination) throws IOException {
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("El reporte no tiene encabezados");
        }
        Document document = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        try (OutputStream out = Files.newOutputStream(destination)) {
            PdfWriter.getInstance(document, out);
            document.open();
            addHeader(document, rows.size() - 1);
            document.add(buildTable(rows));
            document.close();
        } catch (DocumentException e) {
            throw new IOException("No se pudo generar el PDF", e);
        }
    }

    private void addHeader(Document document, int records) throws DocumentException {
        Font brand = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, CHOCOLATE);
        Font subtitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, OLIVE);
        Font muted = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);

        document.add(new Paragraph("BiblioTech Panamá", brand));
        document.add(new Paragraph(title, subtitle));
        Paragraph meta = new Paragraph("Generado el " + LocalDateTime.now().format(TIMESTAMP)
                + " · " + records + " registros", muted);
        meta.setSpacingAfter(12);
        document.add(meta);
    }

    private PdfPTable buildTable(List<String[]> rows) {
        String[] header = rows.get(0);
        PdfPTable table = new PdfPTable(header.length);
        table.setWidthPercentage(100);
        table.setHeaderRows(1);

        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, CREAM);
        for (String text : header) {
            PdfPCell cell = new PdfPCell(new Phrase(text, headerFont));
            cell.setBackgroundColor(CHOCOLATE);
            cell.setBorderColor(CHOCOLATE);
            cell.setPadding(6);
            table.addCell(cell);
        }

        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
        for (int i = 1; i < rows.size(); i++) {
            Color background = i % 2 == 0 ? STRIPE : Color.WHITE;
            for (String text : rows.get(i)) {
                PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, bodyFont));
                cell.setBackgroundColor(background);
                cell.setBorderColor(new Color(0xD8, 0xCC, 0xB8));
                cell.setPadding(5);
                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                table.addCell(cell);
            }
        }
        return table;
    }
}
