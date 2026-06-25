package ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization;

import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.style.Styler.LegendPosition;

final class ChartKit {

    static final Path DIR = Path.of("reports", "charts");
    static final int WIDTH = 1200;
    static final int HEIGHT = 650;

    private ChartKit() {
    }

    static void ensureDir() throws IOException {
        Files.createDirectories(DIR);
    }

    static XYChart xyChart(String title, String xAxisTitle, String yAxisTitle) {
        XYChart chart = new XYChartBuilder()
                .width(WIDTH)
                .height(HEIGHT)
                .title(title)
                .xAxisTitle(xAxisTitle)
                .yAxisTitle(yAxisTitle)
                .build();
        tune(chart);
        chart.getStyler().setDatePattern("yyyy-MM-dd");
        return chart;
    }

    static CategoryChart categoryChart(String title, String xAxisTitle, String yAxisTitle) {
        CategoryChart chart = new CategoryChartBuilder()
                .width(WIDTH)
                .height(HEIGHT)
                .title(title)
                .xAxisTitle(xAxisTitle)
                .yAxisTitle(yAxisTitle)
                .build();
        tune(chart);
        return chart;
    }

    static Path save(XYChart chart, String fileName) throws IOException {
        Path outputPath = path(fileName);
        BitmapEncoder.saveBitmap(chart, stripPng(outputPath), BitmapFormat.PNG);
        return outputPath.toAbsolutePath();
    }

    static Path save(CategoryChart chart, String fileName) throws IOException {
        Path outputPath = path(fileName);
        BitmapEncoder.saveBitmap(chart, stripPng(outputPath), BitmapFormat.PNG);
        return outputPath.toAbsolutePath();
    }

    static Path save(BufferedImage image, String fileName) throws IOException {
        Path outputPath = path(fileName);
        ImageIO.write(image, "png", outputPath.toFile());
        return outputPath.toAbsolutePath();
    }

    private static Path path(String fileName) {
        return DIR.resolve(fileName);
    }

    private static String stripPng(Path path) {
        String value = path.toString();
        if (value.endsWith(".png")) {
            return value.substring(0, value.length() - 4);
        }
        return value;
    }

    private static void tune(XYChart chart) {
        chart.getStyler().setLegendPosition(LegendPosition.InsideNE);
        chart.getStyler().setChartTitleFont(new Font("Arial", Font.BOLD, 20));
        chart.getStyler().setAxisTitleFont(new Font("Arial", Font.PLAIN, 15));
        chart.getStyler().setAxisTickLabelsFont(new Font("Arial", Font.PLAIN, 12));
        chart.getStyler().setLegendFont(new Font("Arial", Font.PLAIN, 13));
    }

    private static void tune(CategoryChart chart) {
        chart.getStyler().setLegendPosition(LegendPosition.InsideNE);
        chart.getStyler().setChartTitleFont(new Font("Arial", Font.BOLD, 20));
        chart.getStyler().setAxisTitleFont(new Font("Arial", Font.PLAIN, 15));
        chart.getStyler().setAxisTickLabelsFont(new Font("Arial", Font.PLAIN, 12));
        chart.getStyler().setLegendFont(new Font("Arial", Font.PLAIN, 13));
    }
}
