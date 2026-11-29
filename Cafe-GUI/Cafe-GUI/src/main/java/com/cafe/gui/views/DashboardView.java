package com.cafe.gui.views;

import com.cafe.gui.Fmt;
import com.cafe.gui.model.Order;
import com.cafe.gui.model.OrderLine;
import com.cafe.gui.service.AppService;
import javafx.collections.FXCollections;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/** Daily revenue and best-selling drinks from completed orders. */
public class DashboardView extends VBox {
    public DashboardView(AppService service) {
        super(16);
        LocalDate todayDate = LocalDate.now();
        Map<LocalDate, Long> revenue = new TreeMap<>();
        Map<String, Integer> sales = new HashMap<>();
        long today = 0;
        long month = 0;

        for (Order order : service.getOrders()) {
            if (!"COMPLETED".equals(order.status())) continue;
            LocalDate orderDate = order.time().toLocalDate();
            if (orderDate.equals(todayDate)) today += order.total();
            if (YearMonth.from(orderDate).equals(YearMonth.from(todayDate))) month += order.total();
            revenue.merge(orderDate, order.total(), Long::sum);
            for (OrderLine line : service.getOrderLines(order.id())) {
                sales.merge(line.getProduct().name(), line.getQuantity(), Integer::sum);
            }
        }

        Label summary = new Label("Today: " + Fmt.money(today) + "     This month: " + Fmt.money(month));
        summary.getStyleClass().add("subtitle");

        // Show all seven days, including days without sales.
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setTitle("Revenue in the last 7 days");
        chart.setLegendVisible(false);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = todayDate.minusDays(i);
            series.getData().add(new XYChart.Data<>(day.toString(), revenue.getOrDefault(day, 0L)));
        }
        chart.getData().add(series);

        List<Map.Entry<String, Integer>> bestSelling = new ArrayList<>(sales.entrySet());
        bestSelling.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        PieChart pie = new PieChart();
        pie.setTitle("Top 5 best-selling drinks");
        pie.setLabelsVisible(true);
        for (int i = 0; i < Math.min(5, bestSelling.size()); i++) {
            Map.Entry<String, Integer> entry = bestSelling.get(i);
            pie.getData().add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
        }
        Label emptyMessage = new Label("No completed orders yet.");
        emptyMessage.getStyleClass().add("muted");
        StackPane bestPanel = new StackPane(pie);
        if (pie.getData().isEmpty()) bestPanel.getChildren().setAll(emptyMessage);

        HBox charts = new HBox(16, chart, bestPanel);
        HBox.setHgrow(chart, Priority.ALWAYS);
        HBox.setHgrow(bestPanel, Priority.ALWAYS);
        chart.setMinWidth(0);
        bestPanel.setMinWidth(0);
        chart.prefWidthProperty().bind(charts.widthProperty().subtract(16).divide(2));
        bestPanel.prefWidthProperty().bind(charts.widthProperty().subtract(16).divide(2));
        VBox.setVgrow(charts, Priority.ALWAYS);
        getChildren().addAll(summary, charts);
    }
}
