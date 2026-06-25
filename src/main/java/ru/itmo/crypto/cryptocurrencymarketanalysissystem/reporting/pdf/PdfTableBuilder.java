package ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf;

import com.lowagie.text.Element;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import java.awt.Color;

final class PdfTableBuilder {

    private static final Color HEADER_BG = new Color(230, 236, 245);
    private static final Color CELL_BG = new Color(245, 247, 250);

    private PdfTableBuilder() {
    }

    static PdfPTable table(int columns) {
        PdfPTable table = new PdfPTable(columns);
        table.setWidthPercentage(100);
        table.setSpacingAfter(8);
        return table;
    }

    static void addHeader(PdfPTable table, ReportFonts fonts, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.tableHeader));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(HEADER_BG);
        cell.setPadding(5);
        table.addCell(cell);
    }

    static void addRow(PdfPTable table, ReportFonts fonts, String left, String right) {
        addCell(table, fonts, left);
        addCell(table, fonts, right);
    }

    static void addCell(PdfPTable table, ReportFonts fonts, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.tableCell));
        cell.setPadding(4);
        cell.setBackgroundColor(CELL_BG);
        table.addCell(cell);
    }
}
