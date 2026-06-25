package ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf;

import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfFormat.date;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfFormat.money;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfFormat.percentAlready;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfFormat.ratioAsPercent;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfFormat.readableEventType;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfFormat.rounded;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfFormat.value;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfTableBuilder.addCell;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfTableBuilder.addHeader;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfTableBuilder.addRow;
import static ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfTableBuilder.table;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Component;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AnomalyEvent;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AssetTypeInfo;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.BasicAssetAnalysis;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketDynamicsAnalysis;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketLeader;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.TrendResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.model.MarketAnalysisReport;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.CorrelationResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityRankingItem;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model.AssetVisualizationCharts;

@Component
public class PdfReport {

    private static final Path OUTPUT_PATH = Path.of("reports", "market-analysis-report.pdf");

    public Path write(MarketAnalysisReport report) {
        return write(report, OUTPUT_PATH);
    }

    public Path write(MarketAnalysisReport report, Path outputPath) {
        try {
            Path normalizedOutputPath = outputPath.toAbsolutePath().normalize();
            Path parent = normalizedOutputPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream outputStream = Files.newOutputStream(normalizedOutputPath)) {
                Document document = new Document(PageSize.A4, 36, 36, 42, 42);
                ReportFonts fonts = ReportFonts.create();
                PdfWriter writer = PdfWriter.getInstance(document, outputStream);
                writer.setPageEvent(new FooterPageEvent(fonts.footer));
                document.open();

                addTitle(document, fonts, report);
                addDataLoadingSection(document, fonts, report);
                addAssetTypesSection(document, fonts, report);
                addAssetReportsSection(document, fonts, report);
                addComparativeReportSection(document, fonts, report);
                addBasicAnalysisSection(document, fonts, report);
                addMarketDynamicsAnalysisSection(document, fonts, report);
                addMarketLeadersSection(document, fonts, report);
                addPriceDynamicsSection(document, fonts, report);
                addVolatilitySection(document, fonts, report);
                addCorrelationSection(document, fonts, report);
                addCorrelationVisualizationSection(document, fonts, report);
                addTrendSection(document, fonts, report);
                addForecastSection(document, fonts, report);
                addAnomalySection(document, fonts, report);
                addConclusionSection(document, fonts, report);

                document.close();
            }
            return normalizedOutputPath;
        } catch (DocumentException | IOException exception) {
            throw new IllegalStateException("Can not make PDF", exception);
        }
    }

    private void addTitle(Document document, ReportFonts fonts, MarketAnalysisReport report) throws DocumentException {
        Paragraph title = new Paragraph("Отчет по анализу криптовалютного рынка", fonts.title);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(8);
        document.add(title);

        Paragraph subtitle = new Paragraph(
                "Тема: Разработка системы анализа криптовалютного рынка на основе открытых данных криптовалютных бирж",
                fonts.normal
        );
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(8);
        document.add(subtitle);

        Paragraph generatedAt = new Paragraph(
                "Дата формирования: " + date(report.generatedAt()),
                fonts.small
        );
        generatedAt.setAlignment(Element.ALIGN_CENTER);
        generatedAt.setSpacingAfter(16);
        document.add(generatedAt);
    }

    private void addDataLoadingSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "1. Результат загрузки данных");
        PdfPTable table = table(2);
        addHeader(table, fonts, "Показатель");
        addHeader(table, fonts, "Значение");
        addRow(table, fonts, "ETL run id", value(report.dataLoadingResult().runId()));
        addRow(table, fonts, "Обработано активов", value(report.dataLoadingResult().assetsProcessed()));
        addRow(table, fonts, "Сохранено свечей", value(report.dataLoadingResult().candlesSaved()));
        addRow(table, fonts, "Сохранено рыночных точек", value(report.dataLoadingResult().marketPointsSaved()));
        document.add(table);
    }

    private void addAssetTypesSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "1.1 \u0412\u0438\u0434\u044b \u043a\u0440\u0438\u043f\u0442\u043e\u0432\u0430\u043b\u044e\u0442\u043d\u044b\u0445 \u0430\u043a\u0442\u0438\u0432\u043e\u0432");
        PdfPTable table = table(4);
        addHeader(table, fonts, "\u0410\u043a\u0442\u0438\u0432");
        addHeader(table, fonts, "\u041d\u0430\u0437\u0432\u0430\u043d\u0438\u0435");
        addHeader(table, fonts, "\u0422\u0438\u043f");
        addHeader(table, fonts, "\u041e\u043f\u0438\u0441\u0430\u043d\u0438\u0435");
        for (AssetTypeInfo assetType : report.marketOverview().assetTypes()) {
            addCell(table, fonts, assetType.symbol());
            addCell(table, fonts, assetType.name());
            addCell(table, fonts, assetType.type());
            addCell(table, fonts, assetType.description());
        }
        document.add(table);
    }

    private void addBasicAnalysisSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "4. Базовый анализ");
        PdfPTable table = table(8);
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Источник");
        addHeader(table, fonts, "Наблюдений");
        addHeader(table, fonts, "Мин. цена");
        addHeader(table, fonts, "Макс. цена");
        addHeader(table, fonts, "Средняя цена");
        addHeader(table, fonts, "Медиана");
        addHeader(table, fonts, "Станд. отклонение");
        for (BasicAssetAnalysis analysis : report.marketOverview().basicAnalysis()) {
            addCell(table, fonts, analysis.assetSymbol());
            addCell(table, fonts, analysis.sourceCode());
            addCell(table, fonts, value(analysis.observationsCount()));
            addCell(table, fonts, money(analysis.minimumPrice()));
            addCell(table, fonts, money(analysis.maximumPrice()));
            addCell(table, fonts, money(analysis.averagePrice()));
            addCell(table, fonts, money(analysis.medianPrice()));
            addCell(table, fonts, money(analysis.priceStandardDeviation()));
        }
        document.add(table);
    }

    private void addMarketDynamicsAnalysisSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "5. Анализ динамики");
        addSubTitle(document, fonts, "Изменение стоимости и объемов торгов");

        PdfPTable priceVolumeTable = table(7);
        addHeader(priceVolumeTable, fonts, "Актив");
        addHeader(priceVolumeTable, fonts, "Нач. цена");
        addHeader(priceVolumeTable, fonts, "Кон. цена");
        addHeader(priceVolumeTable, fonts, "Цена, %");
        addHeader(priceVolumeTable, fonts, "Нач. объем");
        addHeader(priceVolumeTable, fonts, "Кон. объем");
        addHeader(priceVolumeTable, fonts, "Объем, %");
        for (MarketDynamicsAnalysis analysis : report.marketOverview().dynamicsAnalysis()) {
            addCell(priceVolumeTable, fonts, analysis.assetSymbol());
            addCell(priceVolumeTable, fonts, money(analysis.startPrice()));
            addCell(priceVolumeTable, fonts, money(analysis.endPrice()));
            addCell(priceVolumeTable, fonts, percentAlready(analysis.pricePercentageChange()));
            addCell(priceVolumeTable, fonts, money(analysis.startVolume()));
            addCell(priceVolumeTable, fonts, money(analysis.endVolume()));
            addCell(priceVolumeTable, fonts, percentAlready(analysis.volumePercentageChange()));
        }
        document.add(priceVolumeTable);

        addSubTitle(document, fonts, "Анализ рыночной капитализации");
        PdfPTable marketCapTable = table(5);
        addHeader(marketCapTable, fonts, "Актив");
        addHeader(marketCapTable, fonts, "Нач. капитализация");
        addHeader(marketCapTable, fonts, "Кон. капитализация");
        addHeader(marketCapTable, fonts, "Изменение");
        addHeader(marketCapTable, fonts, "Изменение, %");
        for (MarketDynamicsAnalysis analysis : report.marketOverview().dynamicsAnalysis()) {
            addCell(marketCapTable, fonts, analysis.assetSymbol());
            addCell(marketCapTable, fonts, money(analysis.startMarketCap()));
            addCell(marketCapTable, fonts, money(analysis.endMarketCap()));
            addCell(marketCapTable, fonts, money(analysis.marketCapAbsoluteChange()));
            addCell(marketCapTable, fonts, percentAlready(analysis.marketCapPercentageChange()));
        }
        document.add(marketCapTable);
    }

    private void addMarketLeadersSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException, IOException {
        addSectionTitle(document, fonts, "6. Лидеры рынка");
        addChartImage(document, fonts, "Рейтинг активов по капитализации",
                report.visualizationResult().marketCapRankingChart());
        addLeaderTable(document, fonts, "Рейтинг активов по капитализации",
                report.marketOverview().leaders().marketCapLeaders(), false);

        addChartImage(document, fonts, "Рейтинг активов по объему торгов",
                report.visualizationResult().volumeRankingChart());
        addLeaderTable(document, fonts, "Рейтинг активов по объему торгов",
                report.marketOverview().leaders().volumeLeaders(), false);

        addChartImage(document, fonts, "Рейтинг активов по доходности",
                report.visualizationResult().returnRankingChart());
        addLeaderTable(document, fonts, "Рейтинг активов по доходности",
                report.marketOverview().leaders().returnLeaders(), true);
    }

    private void addPriceDynamicsSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "7. Сводная таблица динамики курсов");
        PdfPTable table = table(8);
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Свечей");
        addHeader(table, fonts, "Первая цена");
        addHeader(table, fonts, "Последняя цена");
        addHeader(table, fonts, "Изменение");
        addHeader(table, fonts, "Изменение, %");
        addHeader(table, fonts, "Мин.");
        addHeader(table, fonts, "Макс.");
        for (PriceDynamicsSummary summary : report.priceDynamics()) {
            addCell(table, fonts, summary.assetSymbol());
            addCell(table, fonts, value(summary.candlesCount()));
            addCell(table, fonts, money(summary.firstOpenPrice()));
            addCell(table, fonts, money(summary.lastClosePrice()));
            addCell(table, fonts, money(summary.absoluteChange()));
            addCell(table, fonts, percentAlready(summary.percentageChange()));
            addCell(table, fonts, money(summary.minPrice()));
            addCell(table, fonts, money(summary.maxPrice()));
        }
        document.add(table);
    }

    private void addVolatilitySection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException, IOException {
        addSectionTitle(document, fonts, "8. Волатильность");
        PdfPTable table = table(8);
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Наблюдений");
        addHeader(table, fonts, "Средняя доходность");
        addHeader(table, fonts, "СКО доходности");
        addHeader(table, fonts, "Дневная");
        addHeader(table, fonts, "Недельная");
        addHeader(table, fonts, "Месячная");
        addHeader(table, fonts, "Годовая волатильность");
        for (VolatilityResult result : report.statisticalProcessingResult().volatilityResults()) {
            addCell(table, fonts, result.assetSymbol());
            addCell(table, fonts, value(result.observationsCount()));
            addCell(table, fonts, ratioAsPercent(result.averageReturn()));
            addCell(table, fonts, ratioAsPercent(result.returnStandardDeviation()));
            addCell(table, fonts, ratioAsPercent(result.dailyVolatility()));
            addCell(table, fonts, ratioAsPercent(result.weeklyVolatility()));
            addCell(table, fonts, ratioAsPercent(result.monthlyVolatility()));
            addCell(table, fonts, ratioAsPercent(result.annualizedVolatility()));
        }
        document.add(table);

        addChartImage(document, fonts, "Сравнение дневной, недельной и месячной волатильности",
                report.visualizationResult().volatilityComparisonChart());
        addChartImage(document, fonts, "Наиболее волатильные активы",
                report.visualizationResult().volatilityRankingChart());
        addVolatilityLeaderTable(document, fonts, report.statisticalProcessingResult().volatilityLeaders());
        addChartImage(document, fonts, "Динамика волатильности во времени",
                report.visualizationResult().volatilityDynamicsChart());
    }

    private void addCorrelationSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "9. Отчет по корреляциям");
        PdfPTable table = table(4);
        addHeader(table, fonts, "Пара активов");
        addHeader(table, fonts, "Источник");
        addHeader(table, fonts, "Наблюдений");
        addHeader(table, fonts, "Коэффициент");
        for (CorrelationResult correlation : report.statisticalProcessingResult().correlationResults()) {
            addCell(table, fonts, correlation.baseAssetSymbol() + " / " + correlation.comparedAssetSymbol());
            addCell(table, fonts, correlation.sourceCode());
            addCell(table, fonts, value(correlation.observationsCount()));
            addCell(table, fonts, rounded(correlation.correlationCoefficient(), 4));
        }
        if (report.statisticalProcessingResult().correlationResults().isEmpty()) {
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
        }
        document.add(table);

        addCorrelationRankingTable(
                document,
                fonts,
                "Наиболее связанные активы",
                report.statisticalProcessingResult().strongestCorrelations()
        );
        addCorrelationRankingTable(
                document,
                fonts,
                "Активы с низкой корреляцией",
                report.statisticalProcessingResult().weakestCorrelations()
        );
    }

    private void addTrendSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "10. Рыночные тренды");
        PdfPTable table = table(7);
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Направление");
        addHeader(table, fonts, "Наблюдений");
        addHeader(table, fonts, "Начальная цена");
        addHeader(table, fonts, "Конечная цена");
        addHeader(table, fonts, "Изменение, %");
        addHeader(table, fonts, "Наклон");
        for (TrendResult trend : report.trends()) {
            addCell(table, fonts, trend.assetSymbol());
            addCell(table, fonts, trend.trendDirection());
            addCell(table, fonts, value(trend.observationsCount()));
            addCell(table, fonts, money(trend.startPrice()));
            addCell(table, fonts, money(trend.endPrice()));
            addCell(table, fonts, percentAlready(trend.percentageChange()));
            addCell(table, fonts, rounded(trend.linearRegressionSlope(), 4));
        }
        document.add(table);
    }

    private void addForecastSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException, IOException {
        addSectionTitle(document, fonts, "11. Прогнозирование");
        addChartImage(document, fonts, "Прогноз стоимости актива",
                report.visualizationResult().forecastPriceChart());
        addChartImage(document, fonts, "Прогноз объема торгов",
                report.visualizationResult().forecastVolumeChart());

        PdfPTable table = table(5);
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Дата прогноза");
        addHeader(table, fonts, "Цена");
        addHeader(table, fonts, "Объем");
        addHeader(table, fonts, "Метод");
        for (ForecastResult forecast : report.forecasts()) {
            for (ForecastPoint point : forecast.points()) {
                addCell(table, fonts, forecast.assetSymbol());
                addCell(table, fonts, date(point.forecastTime()));
                addCell(table, fonts, money(point.predictedPrice()));
                addCell(table, fonts, rounded(point.predictedVolume(), 4));
                addCell(table, fonts, forecast.method());
            }
        }
        if (report.forecasts().isEmpty()) {
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
        }
        document.add(table);
    }

    private void addConclusionSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException {
        addSectionTitle(document, fonts, "13. Краткие выводы");
        for (PriceDynamicsSummary summary : report.priceDynamics()) {
            document.add(new Paragraph(
                    "- " + summary.assetSymbol() + ": изменение цены за период "
                            + percentAlready(summary.percentageChange()) + ".",
                    fonts.normal
            ));
        }
        CorrelationResult correlation = report.statisticalProcessingResult().correlationResult();
        document.add(new Paragraph(
                "- Корреляция " + correlation.baseAssetSymbol() + "/" + correlation.comparedAssetSymbol()
                        + " равна " + rounded(correlation.correlationCoefficient(), 4)
                        + ", что показывает сильную положительную связь доходностей.",
                fonts.normal
        ));
        for (TrendResult trend : report.trends()) {
            document.add(new Paragraph(
                    "- Для " + trend.assetSymbol() + " определен тренд " + trend.trendDirection()
                            + " с силой " + percentAlready(trend.trendStrength()) + ".",
                    fonts.normal
            ));
        }
        document.add(new Paragraph(
                "- Обнаружено аномальных событий: " + report.anomalyEvents().size() + ".",
                fonts.normal
        ));
    }

    private void addAssetReportsSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException, IOException {
        addSectionTitle(document, fonts, "2. Отчет по активу");
        boolean firstAsset = true;
        for (AssetVisualizationCharts charts : report.visualizationResult().assetCharts()) {
            if (!firstAsset) {
                document.newPage();
            }
            firstAsset = false;
            addSubTitle(document, fonts, charts.assetSymbol());
            addChartImage(document, fonts, "Динамика цены", charts.priceChart());
            addChartImage(document, fonts, "Объемы торгов", charts.volumeChart());
            addChartImage(document, fonts, "Доходность", charts.returnsChart());
        }
    }

    private void addComparativeReportSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException, IOException {
        addSectionTitle(document, fonts, "3. Сравнительный отчет");
        addChartImage(document, fonts, "Сравнение нескольких криптовалют по нормализованной цене",
                report.visualizationResult().priceComparisonChart());
        addChartImage(document, fonts, "Сравнение капитализации",
                report.visualizationResult().marketCapComparisonChart());
        addChartImage(document, fonts, "Сравнение объемов торгов",
                report.visualizationResult().volumeComparisonChart());
    }

    private void addCorrelationVisualizationSection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException, IOException {
        addChartImage(document, fonts, "Матрица корреляций",
                report.visualizationResult().correlationHeatmapChart());
        addChartImage(document, fonts, "Граф взаимосвязей активов",
                report.visualizationResult().correlationGraphChart());
        addChartImage(document, fonts, "Динамика корреляции во времени",
                report.visualizationResult().correlationDynamicsChart());
    }

    private void addAnomalySection(Document document, ReportFonts fonts, MarketAnalysisReport report)
            throws DocumentException, IOException {
        document.newPage();
        addSectionTitle(document, fonts, "12. Отчет по аномалиям");
        addChartImage(document, fonts, "Количество обнаруженных событий",
                report.visualizationResult().anomaliesChart());

        PdfPTable table = table(6);
        addHeader(table, fonts, "Дата");
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Тип события");
        addHeader(table, fonts, "Значение");
        addHeader(table, fonts, "Порог");
        addHeader(table, fonts, "Описание");
        for (AnomalyEvent event : report.anomalyEvents().stream().limit(25).toList()) {
            addCell(table, fonts, date(event.eventTime()));
            addCell(table, fonts, event.assetSymbol());
            addCell(table, fonts, readableEventType(event.eventType()));
            addCell(table, fonts, rounded(event.metricValue(), 2));
            addCell(table, fonts, rounded(event.thresholdValue(), 2));
            addCell(table, fonts, event.description());
        }
        if (report.anomalyEvents().isEmpty()) {
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "Аномальные события не обнаружены");
        }
        document.add(table);

        if (report.anomalyEvents().size() > 25) {
            document.add(new Paragraph(
                    "В таблице показаны первые 25 событий из " + report.anomalyEvents().size() + ".",
                    fonts.small
            ));
        }
    }

    private void addLeaderTable(
            Document document,
            ReportFonts fonts,
            String title,
            List<MarketLeader> leaders,
            boolean percentValue
    ) throws DocumentException {
        addSubTitle(document, fonts, title);
        PdfPTable table = table(3);
        addHeader(table, fonts, "Место");
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Значение");
        for (MarketLeader leader : leaders) {
            addCell(table, fonts, value(leader.rank()));
            addCell(table, fonts, leader.assetSymbol());
            addCell(table, fonts, percentValue ? percentAlready(leader.value()) : money(leader.value()));
        }
        if (leaders.isEmpty()) {
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
        }
        document.add(table);
    }

    private void addVolatilityLeaderTable(
            Document document,
            ReportFonts fonts,
            List<VolatilityRankingItem> leaders
    ) throws DocumentException {
        addSubTitle(document, fonts, "Наиболее волатильные активы за период");
        PdfPTable table = table(6);
        addHeader(table, fonts, "Место");
        addHeader(table, fonts, "Актив");
        addHeader(table, fonts, "Дневная");
        addHeader(table, fonts, "Недельная");
        addHeader(table, fonts, "Месячная");
        addHeader(table, fonts, "Годовая");
        for (VolatilityRankingItem leader : leaders) {
            addCell(table, fonts, value(leader.rank()));
            addCell(table, fonts, leader.assetSymbol());
            addCell(table, fonts, ratioAsPercent(leader.dailyVolatility()));
            addCell(table, fonts, ratioAsPercent(leader.weeklyVolatility()));
            addCell(table, fonts, ratioAsPercent(leader.monthlyVolatility()));
            addCell(table, fonts, ratioAsPercent(leader.annualizedVolatility()));
        }
        if (leaders.isEmpty()) {
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
        }
        document.add(table);
    }

    private void addCorrelationRankingTable(
            Document document,
            ReportFonts fonts,
            String title,
            List<CorrelationResult> correlations
    ) throws DocumentException {
        addSubTitle(document, fonts, title);
        PdfPTable table = table(4);
        addHeader(table, fonts, "Место");
        addHeader(table, fonts, "Пара");
        addHeader(table, fonts, "Коэффициент");
        addHeader(table, fonts, "Модуль коэффициента");
        for (int index = 0; index < correlations.size(); index++) {
            CorrelationResult result = correlations.get(index);
            addCell(table, fonts, value(index + 1));
            addCell(table, fonts, result.baseAssetSymbol() + " / " + result.comparedAssetSymbol());
            addCell(table, fonts, rounded(result.correlationCoefficient(), 4));
            addCell(table, fonts, rounded(result.correlationCoefficient().abs(), 4));
        }
        if (correlations.isEmpty()) {
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
            addCell(table, fonts, "-");
        }
        document.add(table);
    }

    private void addSectionTitle(Document document, ReportFonts fonts, String text) throws DocumentException {
        Paragraph paragraph = new Paragraph(text, fonts.section);
        paragraph.setSpacingBefore(12);
        paragraph.setSpacingAfter(8);
        document.add(paragraph);
    }

    private void addSubTitle(Document document, ReportFonts fonts, String text) throws DocumentException {
        Paragraph paragraph = new Paragraph(text, fonts.section);
        paragraph.setSpacingBefore(8);
        paragraph.setSpacingAfter(4);
        document.add(paragraph);
    }

    private void addChartImage(Document document, ReportFonts fonts, String caption, Path chartPath)
            throws DocumentException, IOException {
        if (chartPath == null || !Files.exists(chartPath)) {
            document.add(new Paragraph(caption + ": график не найден.", fonts.small));
            return;
        }

        Image image = Image.getInstance(chartPath.toAbsolutePath().toString());
        float maxWidth = document.getPageSize().getWidth() - document.leftMargin() - document.rightMargin();
        image.scaleToFit(maxWidth, 245);
        image.setAlignment(Element.ALIGN_CENTER);
        image.setSpacingAfter(8);

        Paragraph captionParagraph = new Paragraph(caption, fonts.small);
        captionParagraph.setAlignment(Element.ALIGN_CENTER);
        captionParagraph.setSpacingAfter(4);

        PdfPCell cell = new PdfPCell();
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setPadding(0);
        cell.addElement(captionParagraph);
        cell.addElement(image);

        PdfPTable wrapper = new PdfPTable(1);
        wrapper.setWidthPercentage(100);
        wrapper.setSpacingBefore(6);
        wrapper.setSpacingAfter(8);
        wrapper.setKeepTogether(true);
        wrapper.addCell(cell);
        document.add(wrapper);
    }

    private static final class FooterPageEvent extends PdfPageEventHelper {

        private final Font footerFont;

        private FooterPageEvent(Font footerFont) {
            this.footerFont = footerFont;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Phrase footer = new Phrase("Страница " + writer.getPageNumber(), footerFont);
            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    footer,
                    (document.left() + document.right()) / 2,
                    document.bottom() - 18,
                    0
            );
        }
    }
}
