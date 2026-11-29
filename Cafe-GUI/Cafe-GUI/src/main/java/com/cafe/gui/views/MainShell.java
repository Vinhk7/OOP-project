package com.cafe.gui.views;

import com.cafe.gui.model.User;
import com.cafe.gui.service.AppService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import java.util.ArrayList;
import java.util.List;

/** Keeps the management screen separate from the point-of-sale screen. */
public class MainShell {
    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final Label pageTitle = new Label();
    private final VBox sidebar = new VBox(6);
    private final List<Runnable> navActions = new ArrayList<>();
    private final AppService service;
    private final User user;
    private final Runnable onLogout;
    private Button activeBtn;

    public MainShell(AppService service, User user, Runnable onLogout) {
        this.service = service;
        this.user = user;
        this.onLogout = onLogout;

        sidebar.setPadding(new Insets(16));
        sidebar.setPrefWidth(210);
        sidebar.getStyleClass().add("sidebar");

        pageTitle.getStyleClass().add("title");
        Label who = new Label(user.fullName() + " (" + user.role() + ")");
        who.getStyleClass().add("muted");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> onLogout.run());
        logout.setTooltip(new Tooltip("Ctrl+L"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, pageTitle, spacer, who, logout);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(14, 24, 14, 24));
        top.getStyleClass().add("topbar");

        content.setPadding(new Insets(20));
        root.setLeft(sidebar);
        root.setTop(top);
        root.setCenter(content);
        root.getStyleClass().add("app-bg");

        // Shortcuts are updated when switching between Admin Panel and POS.
        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) updateShortcuts(newScene);
        });

        if (user.isManager()) showAdminPanel();
        else showPosPanel();
    }

    private void resetSidebar(String title) {
        sidebar.getChildren().clear();
        navActions.clear();
        activeBtn = null;

        Label brand = new Label("☕ Coffee");
        brand.getStyleClass().add("brand");
        Label section = new Label(title);
        section.getStyleClass().add("section-label");
        sidebar.getChildren().addAll(brand, section);
    }

    private void showAdminPanel() {
        if (!user.isManager()) return;
        resetSidebar("ADMIN PANEL");

        Button dashboard = addNav("Dashboard", () -> show("Admin Panel - Dashboard", new DashboardView(service)));
        addNav("Products", () -> show("Admin Panel - Products", new ProductsView(service, true)));
        addNav("Categories", () -> show("Admin Panel - Categories", new CategoriesView(service)));
        addNav("Toppings", () -> show("Admin Panel - Toppings", new ToppingsView(service)));
        addNav("Employees", () -> show("Admin Panel - Employees", new EmployeesView(service, user)));
        addNav("Customers", () -> show("Admin Panel - Customers", new CustomersView(service)));
        addNav("Order History", () -> show("Admin Panel - Order History", new OrdersView(service)));

        sidebar.getChildren().add(new Separator());
        Button posButton = addNav("Open POS", this::showPosPanel);
        posButton.getStyleClass().add("primary");

        setActiveNav(dashboard);
        show("Admin Panel - Dashboard", new DashboardView(service));
        refreshShortcuts();
    }

    private void showPosPanel() {
        resetSidebar("POINT OF SALE");

        Button newOrder = addNav("New Order", this::showOrder);
        addNav("Orders", () -> show("POS - Orders", new OrdersView(service)));
        addNav("Menu", () -> show("POS - Menu", new ProductsView(service, false)));

        if (user.isManager()) {
            sidebar.getChildren().add(new Separator());
            Button back = addNav("Back to Admin", this::showAdminPanel);
            back.getStyleClass().add("primary");
        }

        setActiveNav(newOrder);
        showOrder();
        refreshShortcuts();
    }

    private Button addNav(String label, Runnable action) {
        Button button = new Button(label);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("nav");
        Runnable navigate = () -> {
            setActiveNav(button);
            action.run();
        };
        button.setOnAction(e -> navigate.run());
        navActions.add(navigate);
        if (navActions.size() <= 9) {
            button.setTooltip(new Tooltip("Ctrl+" + navActions.size()));
        }
        sidebar.getChildren().add(button);
        return button;
    }

    private void setActiveNav(Button button) {
        if (activeBtn != null) activeBtn.getStyleClass().remove("active");
        activeBtn = button;
        if (activeBtn != null && !activeBtn.getStyleClass().contains("active")) {
            activeBtn.getStyleClass().add("active");
        }
    }

    private void updateShortcuts(Scene scene) {
        for (int i = 1; i <= 9; i++) {
            scene.getAccelerators().remove(new KeyCodeCombination(
                    KeyCode.valueOf("DIGIT" + i), KeyCombination.CONTROL_DOWN));
        }
        for (int i = 0; i < Math.min(navActions.size(), 9); i++) {
            scene.getAccelerators().put(new KeyCodeCombination(
                    KeyCode.valueOf("DIGIT" + (i + 1)), KeyCombination.CONTROL_DOWN), navActions.get(i));
        }
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.L, KeyCombination.CONTROL_DOWN), onLogout);
    }

    private void refreshShortcuts() {
        if (root.getScene() != null) updateShortcuts(root.getScene());
    }

    private void show(String title, Node view) {
        pageTitle.setText(title);
        content.getChildren().setAll(view);
    }

    private void showOrder() {
        show("POS - New Order", new OrderView(service, user, this::showOrder));
    }

    public Parent getRoot() {
        return root;
    }
}
