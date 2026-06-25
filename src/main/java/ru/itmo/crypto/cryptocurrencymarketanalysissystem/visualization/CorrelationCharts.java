package ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.CorrelationResult;

final class CorrelationCharts {

    private static final Font TITLE_FONT = new Font("Arial", Font.BOLD, 30);
    private static final Font TEXT_FONT = new Font("Arial", Font.PLAIN, 22);
    private static final Font SMALL_FONT = new Font("Arial", Font.PLAIN, 18);

    private CorrelationCharts() {
    }

    static Path heatmap(CorrelationResult correlation) throws IOException {
        BufferedImage image = blankImage();
        Graphics2D g = image.createGraphics();
        try {
            prepare(g);
            g.setColor(Color.BLACK);
            g.setFont(TITLE_FONT);
            g.drawString("Тепловая карта корреляций", 360, 70);

            List<String> labels = List.of(correlation.baseAssetSymbol(), correlation.comparedAssetSymbol());
            double coefficient = correlation.correlationCoefficient().doubleValue();
            double[][] matrix = {{1, coefficient}, {coefficient, 1}};
            int startX = 360;
            int startY = 150;
            int cell = 180;

            g.setFont(TEXT_FONT);
            for (int i = 0; i < labels.size(); i++) {
                g.drawString(labels.get(i), startX + i * cell + 65, startY - 24);
                g.drawString(labels.get(i), startX - 90, startY + i * cell + 105);
            }

            for (int row = 0; row < matrix.length; row++) {
                for (int col = 0; col < matrix[row].length; col++) {
                    int x = startX + col * cell;
                    int y = startY + row * cell;
                    g.setColor(colorFor(matrix[row][col]));
                    g.fillRect(x, y, cell, cell);
                    g.setColor(Color.BLACK);
                    g.setStroke(new BasicStroke(2));
                    g.drawRect(x, y, cell, cell);
                    g.drawString(String.format(Locale.US, "%.4f", matrix[row][col]), x + 55, y + 100);
                }
            }

            g.setFont(SMALL_FONT);
            g.drawString("-1: отрицательная связь, 0: связи нет, 1: положительная связь", 300, 560);
        } finally {
            g.dispose();
        }
        return ChartKit.save(image, "correlation-heatmap.png");
    }

    static Path graph(CorrelationResult correlation) throws IOException {
        BufferedImage image = blankImage();
        Graphics2D g = image.createGraphics();
        try {
            prepare(g);
            g.setColor(Color.BLACK);
            g.setFont(TITLE_FONT);
            g.drawString("Граф взаимосвязей активов", 390, 70);

            int leftX = 330;
            int rightX = 870;
            int nodeY = 330;
            int radius = 90;
            double coefficient = correlation.correlationCoefficient().doubleValue();
            float strokeWidth = (float) Math.max(4, Math.abs(coefficient) * 16);

            g.setStroke(new BasicStroke(strokeWidth));
            g.setColor(colorFor(coefficient).darker());
            g.draw(new Line2D.Double(leftX + radius, nodeY, rightX - radius, nodeY));
            g.setColor(Color.BLACK);
            g.setFont(TEXT_FONT);
            g.drawString("r = " + String.format(Locale.US, "%.4f", coefficient), 545, nodeY - 30);

            drawNode(g, leftX, nodeY, radius, correlation.baseAssetSymbol());
            drawNode(g, rightX, nodeY, radius, correlation.comparedAssetSymbol());
            g.setFont(SMALL_FONT);
            g.drawString("Толщина линии отражает силу корреляции", 420, 560);
        } finally {
            g.dispose();
        }
        return ChartKit.save(image, "correlation-graph.png");
    }

    private static BufferedImage blankImage() {
        BufferedImage image = new BufferedImage(ChartKit.WIDTH, ChartKit.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, ChartKit.WIDTH, ChartKit.HEIGHT);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static Color colorFor(double value) {
        double normalized = Math.max(-1, Math.min(1, value));
        if (normalized >= 0) {
            int greenBlue = 230 - (int) (120 * normalized);
            return new Color(255, greenBlue, greenBlue);
        }
        int redGreen = 230 - (int) (120 * Math.abs(normalized));
        return new Color(redGreen, redGreen, 255);
    }

    private static void drawNode(Graphics2D g, int centerX, int centerY, int radius, String label) {
        g.setColor(new Color(230, 236, 245));
        g.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(3));
        g.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
        g.setFont(TITLE_FONT);
        g.drawString(label, centerX - 38, centerY + 10);
    }

    private static void prepare(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
}
