package ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf;

import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.BaseFont;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

final class ReportFonts {

    final Font title;
    final Font section;
    final Font normal;
    final Font small;
    final Font tableHeader;
    final Font tableCell;
    final Font footer;

    private ReportFonts(
            Font title,
            Font section,
            Font normal,
            Font small,
            Font tableHeader,
            Font tableCell,
            Font footer
    ) {
        this.title = title;
        this.section = section;
        this.normal = normal;
        this.small = small;
        this.tableHeader = tableHeader;
        this.tableCell = tableCell;
        this.footer = footer;
    }

    static ReportFonts create() throws DocumentException, IOException {
        BaseFont baseFont = BaseFont.createFont(resolveFontPath(), BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
        return new ReportFonts(
                new Font(baseFont, 18, Font.BOLD, Color.BLACK),
                new Font(baseFont, 13, Font.BOLD, Color.BLACK),
                new Font(baseFont, 10, Font.NORMAL, Color.BLACK),
                new Font(baseFont, 9, Font.NORMAL, Color.DARK_GRAY),
                new Font(baseFont, 8, Font.BOLD, Color.BLACK),
                new Font(baseFont, 8, Font.NORMAL, Color.BLACK),
                new Font(baseFont, 8, Font.NORMAL, Color.DARK_GRAY)
        );
    }

    private static String resolveFontPath() {
        List<String> candidates = List.of(
                "C:/Windows/Fonts/arial.ttf",
                "C:/Windows/Fonts/times.ttf",
                "C:/Windows/Fonts/calibri.ttf"
        );
        for (String candidate : candidates) {
            if (Files.exists(Path.of(candidate))) {
                return candidate;
            }
        }
        return BaseFont.HELVETICA;
    }
}
