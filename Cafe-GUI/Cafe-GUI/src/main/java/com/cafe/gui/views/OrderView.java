package com.cafe.gui.views;

import com.cafe.gui.Fmt;
import com.cafe.gui.model.*;
import com.cafe.gui.service.AppService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.TextAlignment;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Left: menu cards (search + category filter). Right: current order with running total. */
public class OrderView extends HBox {
    private final AppService service;
    private final ObservableList<OrderLine> lines = FXCollections.observableArrayList();
    private final ListView<OrderLine> list = new ListView<>(lines);
    private final Label total = new Label();
    private final FlowPane cards = new FlowPane(12, 12);
    private final TextField search = new TextField();
    private final ComboBox<Category> filter = new ComboBox<>();
    private static final Category ALL = new Category(0, "All");
    private double currentCardWidth = 138;
    private final Map<String, Image> imageCache = new HashMap<>();

    public OrderView(AppService service, User user, Runnable onDone) {
        super(20);
        this.service = service;

        // ----- Left: Menu -----
        search.setPromptText("Search drinks…");
        filter.getItems().add(ALL);
        filter.getItems().addAll(service.getCategories());
        filter.setValue(ALL);
        search.textProperty().addListener((o, a, b) -> refreshCards());
        filter.valueProperty().addListener((o, a, b) -> refreshCards());

        HBox tools = new HBox(10, search, filter);
        HBox.setHgrow(search, Priority.ALWAYS);

        ScrollPane scroll = new ScrollPane(cards);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("clear-scroll");
        scroll.viewportBoundsProperty().addListener((obs, oldB, newB) -> {
            double available = newB.getWidth() - 4;
            if (available <= 0) return;
            double minColWidth = 130;
            int cols = Math.max(2, (int) ((available + 12) / (minColWidth + 12)));
            double newCardW = Math.floor((available - 12 * (cols - 1)) / cols);
            if (Math.abs(newCardW - currentCardWidth) >= 1) {
                currentCardWidth = newCardW;
                refreshCards();
            }
        });

        VBox left = new VBox(12, tools, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        HBox.setHgrow(left, Priority.ALWAYS);

        // ----- Right: Current Order -----
        Label head = new Label("Current Order");
        head.getStyleClass().add("subtitle");

        list.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(OrderLine l, boolean empty) {
                super.updateItem(l, empty);
                if (empty || l == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label name = new Label(l.getProduct().name());
                    name.setStyle("-fx-font-weight: bold; -fx-text-fill: #2B2118;");
                    Label unitPrice = new Label(l.getSize() + ", " + l.getSugarLevel() + "% sugar, "
                            + l.getIceLevel() + "% ice | " + Fmt.money(l.getUnitPrice())
                            + " x " + l.getQuantity());
                    unitPrice.getStyleClass().add("muted");
                    VBox info = new VBox(2, name, unitPrice);

                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);

                    Label sub = new Label(Fmt.money(l.getSubtotal()));
                    sub.setStyle("-fx-font-weight: bold; -fx-text-fill: #6F4E37;");

                    HBox row = new HBox(8, info, spacer, sub);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(4, 2, 4, 2));
                    setText(null);
                    setGraphic(row);
                }
            }
        });
        list.setPlaceholder(new Label("No drinks yet.\nClick a drink on the left to add."));

        Button plus = new Button("+");
        Button minus = new Button("–");
        Button remove = new Button("Remove");
        plus.setOnAction(e -> changeQty(1));
        minus.setOnAction(e -> changeQty(-1));
        remove.setOnAction(e -> {
            lines.remove(list.getSelectionModel().getSelectedItem());
            refreshTotal();
        });
        Region qtySpacer = new Region();
        HBox.setHgrow(qtySpacer, Priority.ALWAYS);
        HBox qtyBar = new HBox(8, plus, minus, qtySpacer, remove);

        total.getStyleClass().add("total");
        Button clearBtn = new Button("Clear");
        clearBtn.setOnAction(e -> {
            lines.clear();
            refreshTotal();
        });
        clearBtn.setTooltip(new Tooltip("Esc"));

        ComboBox<String> payment = new ComboBox<>(FXCollections.observableArrayList("CASH", "QR"));
        payment.setValue("CASH");
        payment.setPrefWidth(96);
        payment.setMinWidth(96);
        TextField customerPhone = new TextField();
        customerPhone.setPromptText("Customer phone (optional)");
        TextField usePoints = new TextField("0");
        usePoints.setPromptText("Enter loyalty points to redeem (0 for none)");
        Label pointsHint = new Label("Note: enter 0 if the customer does not want to use loyalty points.");
        pointsHint.getStyleClass().add("muted");
        pointsHint.setWrapText(true);

        ComboBox<Customer> savedCustomers = new ComboBox<>();
        savedCustomers.getItems().setAll(service.getCustomers());
        savedCustomers.setPromptText("Select saved customer");
        savedCustomers.setMaxWidth(Double.MAX_VALUE);
        // Refresh the list when it opens, so newly saved customers appear here.
        savedCustomers.setOnShowing(e -> {
            String currentPhone = customerPhone.getText().trim();
            savedCustomers.getItems().setAll(service.getCustomers());
            for (Customer c : savedCustomers.getItems()) {
                if (c.phone().equals(currentPhone)) {
                    savedCustomers.setValue(c);
                    break;
                }
            }
        });

// Display customer names together with their phone numbers
        savedCustomers.setConverter(new javafx.util.StringConverter<Customer>() {
            @Override
            public String toString(Customer customer) {
                if (customer == null) {
                    return "";
                }

                return customer.fullName() + " - " + customer.phone();
            }

            @Override
            public Customer fromString(String text) {
                return null;
            }
        });

        Label customerStatus = new Label("Walk-in customer");
        customerStatus.getStyleClass().add("muted");
        // Choosing a saved customer fills the phone field automatically.
        savedCustomers.setOnAction(e -> {
            Customer selected = savedCustomers.getValue();
            if (selected != null) {
                customerPhone.setText(selected.phone());
            }
        });

        // Typing a phone number also checks whether that customer exists.
        customerPhone.textProperty().addListener((obs, oldValue, newValue) -> {
            String phone = newValue == null ? "" : newValue.trim();
            Customer found = phone.isEmpty() ? null : service.findCustomer(phone);
            customerStatus.setText(phone.isEmpty() ? "Walk-in customer"
                    : found == null ? "Customer not found"
                    : found.fullName() + " (" + found.points() + " points)");

            Customer selected = savedCustomers.getValue();
            if (selected != null && !selected.phone().equals(phone)) {
                savedCustomers.getSelectionModel().clearSelection();
            }
        });

        Button addCustomer = new Button("+ Customer");

        addCustomer.setOnAction(e -> {
            // Use the same customer service as the Admin Panel
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Add customer");
            dialog.setHeaderText("Enter the customer's name and phone number");

            TextField customerName = new TextField();
            customerName.setPromptText("Full name");

            TextField newPhone = new TextField(customerPhone.getText().trim());
            newPhone.setPromptText("Phone number (9-11 digits)");

            GridPane fields = new GridPane();
            fields.setHgap(10);
            fields.setVgap(10);
            fields.setPadding(new Insets(12));

            fields.addRow(0, new Label("Full name"), customerName);
            fields.addRow(1, new Label("Phone"), newPhone);

            dialog.getDialogPane().setContent(fields);

            ButtonType save = new ButtonType(
                    "Save customer", ButtonBar.ButtonData.OK_DONE
            );

            dialog.getDialogPane().getButtonTypes().addAll(
                    save, ButtonType.CANCEL
            );

            Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);

            saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
                String name = customerName.getText().trim();
                String phone = newPhone.getText().trim();

                // Check the customer's information
                if (name.isBlank() || !phone.matches("\\d{9,11}")) {
                    new Alert(Alert.AlertType.ERROR,
                            "Please enter a name and a phone number with 9-11 digits.")
                            .showAndWait();
                    event.consume();
                    return;
                }

                // Do not allow duplicate phone numbers
                if (service.findCustomer(phone) != null) {
                    new Alert(Alert.AlertType.ERROR,
                            "This phone number already belongs to a customer.")
                            .showAndWait();
                    event.consume();
                    return;
                }

                if (!service.addCustomer(name, phone)) {
                    new Alert(Alert.AlertType.ERROR,
                            "Could not save the customer. Please check the information.")
                            .showAndWait();
                    event.consume();
                    return;
                }

                // Show the new customer in the POS
                savedCustomers.getItems().setAll(service.getCustomers());
                Customer added = service.findCustomer(phone);
                savedCustomers.getSelectionModel().select(added);
                customerPhone.setText(phone);

                new Alert(Alert.AlertType.INFORMATION,
                        "Customer saved. You can find them in Admin Panel > Customers.")
                        .showAndWait();
            });

            dialog.showAndWait();
        });
        HBox paymentBar = new HBox(8, payment, customerPhone);
        HBox.setHgrow(customerPhone, Priority.ALWAYS);
        Region customerSpacer = new Region();
        HBox.setHgrow(customerSpacer, Priority.ALWAYS);
        HBox customerBar = new HBox(8, customerStatus, customerSpacer, addCustomer);
        customerBar.setAlignment(Pos.CENTER_LEFT);

        Button confirm = new Button("Confirm Order");
        confirm.getStyleClass().add("primary");
        confirm.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(confirm, Priority.ALWAYS);
        confirm.setTooltip(new Tooltip("Ctrl+Enter"));

        confirm.setOnAction(e -> {
            if (lines.isEmpty()) {
                new Alert(Alert.AlertType.INFORMATION, "Please add at least one drink.").showAndWait();
                return;
            }

            // An empty points field means the customer does not use any points.
            String pointsText = usePoints.getText().trim();
            int points = 0;

            if (!pointsText.isEmpty()) {
                try {
                    points = Integer.parseInt(pointsText);
                } catch (NumberFormatException ex) {
                    new Alert(Alert.AlertType.ERROR, "Please enter a valid number of points.").showAndWait();
                    return;
                }
            }

            if (points < 0) {
                new Alert(Alert.AlertType.ERROR, "Points cannot be negative.").showAndWait();
                return;
            }

            if (payment.getValue() == null) {
                new Alert(Alert.AlertType.ERROR, "Please select a payment method.").showAndWait();
                return;
            }

            try {
                String phone = customerPhone.getText().trim();
                Customer customer = phone.isEmpty() ? null : service.findCustomer(phone);
                if (!phone.isEmpty() && customer == null) {
                    new Alert(Alert.AlertType.ERROR, "Customer not found. Use Find or add a customer first.").showAndWait();
                    return;
                }
                long subtotal = 0;
                for (OrderLine line : lines) subtotal = Math.addExact(subtotal, line.getSubtotal());
                if (points > subtotal || (points > 0 && (customer == null || customer.points() < points))) {
                    new Alert(Alert.AlertType.ERROR, "Not enough loyalty points for this order.").showAndWait();
                    return;
                }

                // Preview the receipt before saving the order.
                if (!confirmReceipt(lines, customer, subtotal - points, points, payment.getValue())) return;
                service.createOrder(user.id(), new ArrayList<>(lines), payment.getValue(), phone, points);
                new Alert(Alert.AlertType.INFORMATION,
                        "Order created successfully.").showAndWait();
                onDone.run();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                String message = ex.getMessage();
                if (message == null || message.isBlank()) message = "Invalid order information.";
                new Alert(Alert.AlertType.ERROR, message).showAndWait();
            } catch (ArithmeticException ex) {
                new Alert(Alert.AlertType.ERROR, "The order total is too large.").showAndWait();
            }
        });
        HBox actions = new HBox(10, clearBtn, confirm);

        VBox right = new VBox(10, head, list, qtyBar, new Separator(), total,
                new Label("Payment and customer"), savedCustomers, paymentBar,
                customerBar, usePoints, pointsHint, actions);
        right.setPrefWidth(360);
        right.setPadding(new Insets(18));
        right.getStyleClass().add("card");
        VBox.setVgrow(list, Priority.ALWAYS);

        getChildren().addAll(left, right);
        addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE) {
                lines.clear();
                refreshTotal();
                e.consume();
            } else if (e.getCode() == javafx.scene.input.KeyCode.ENTER && e.isControlDown()) {
                confirm.fire();
                e.consume();
            }
        });

        refreshCards();
        refreshTotal();
        lines.addListener((javafx.collections.ListChangeListener<OrderLine>) c -> refreshTotal());
    }

    private void refreshCards() {
        cards.getChildren().clear();
        String q = search.getText() == null ? "" : search.getText().toLowerCase().trim();
        Category cat = filter.getValue();

        double cardW = currentCardWidth;
        double imgW = Math.max(90, cardW - 22);
        double imgH = Math.round(imgW * 0.65);
        double cardH = imgH + 78;

        for (Product p : service.getProducts()) {
            if (!p.available()) continue;
            if (!q.isEmpty() && !p.name().toLowerCase().contains(q)) continue;
            if (cat != null && cat.id() != 0 && p.categoryId() != cat.id()) continue;

            Node thumb = createProductImage(p, imgW, imgH);

            Label name = new Label(p.name());
            name.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
            name.setWrapText(true);
            name.setMaxWidth(imgW);
            name.setAlignment(Pos.CENTER);
            name.setTextAlignment(TextAlignment.CENTER);

            Label price = new Label(Fmt.money(p.price()));
            price.setStyle("-fx-text-fill: #6F4E37; -fx-font-weight: 600;");

            VBox box = new VBox(6, thumb, name, price);
            box.setAlignment(Pos.CENTER);
            box.setMaxWidth(cardW - 10);

            Button b = new Button();
            b.setGraphic(box);
            b.setPrefSize(cardW, cardH);
            b.setMinWidth(cardW);
            b.setMaxWidth(cardW);
            b.getStyleClass().add("product-card");
            b.setDisable(!p.available());
            b.setOnAction(e -> addProduct(p));
            cards.getChildren().add(b);
        }
        if (cards.getChildren().isEmpty()) {
            Label none = new Label("No drinks match your search.");
            none.getStyleClass().add("muted");
            cards.getChildren().add(none);
        }
    }

    private Node createProductImage(Product p, double targetW, double targetH) {
        String path = p.imagePath();
        if (path != null && !path.isBlank()) {
            Image img = loadImageSmart(path);
            if (img != null && !img.isError() && img.getWidth() > 0 && img.getHeight() > 0) {
                double targetRatio = targetW / targetH;
                double imgW = img.getWidth();
                double imgH = img.getHeight();
                double imgRatio = imgW / imgH;

                double cropW, cropH, cropX, cropY;
                if (imgRatio > targetRatio) {
                    cropH = imgH;
                    cropW = imgH * targetRatio;
                    cropX = (imgW - cropW) / 2.0;
                    cropY = 0;
                } else {
                    cropW = imgW;
                    cropH = imgW / targetRatio;
                    cropX = 0;
                    cropY = (imgH - cropH) / 2.0;
                }

                ImageView iv = new ImageView(img);
                iv.setViewport(new Rectangle2D(cropX, cropY, cropW, cropH));
                iv.setFitWidth(targetW);
                iv.setFitHeight(targetH);
                iv.setPreserveRatio(true);
                iv.setSmooth(true);

                Rectangle clip = new Rectangle(targetW, targetH);
                clip.setArcWidth(14);
                clip.setArcHeight(14);
                iv.setClip(clip);
                return iv;
            } else {
                System.out.println("Could not load image for " + p.name() + " -> " + path);
            }
        }

        Label placeholder = new Label("☕");
        placeholder.setPrefSize(targetW, targetH);
        placeholder.setAlignment(Pos.CENTER);
        placeholder.setStyle("-fx-background-color: #F4EFEA; -fx-background-radius: 10; -fx-font-size: 24px;");
        return placeholder;
    }

    private Image loadImageSmart(String rawPath) {
        if (imageCache.containsKey(rawPath)) return imageCache.get(rawPath);
        Image found = findImage(rawPath);
        imageCache.put(rawPath, found);
        return found;
    }

    private Image findImage(String rawPath) {
        String base = rawPath.replaceFirst("\\.[^.]+$", "");
        String[] prefixes = rawPath.startsWith("/") ? new String[]{""} : new String[]{"/images/", "/images/"};
        String[] exts = {"", ".png", ".jpg", ".jpeg"};

        for (String prefix : prefixes) {
            for (String ext : exts) {
                String candidate = ext.isEmpty() ? prefix + rawPath : prefix + base + ext;
                if (!candidate.startsWith("/")) candidate = "/" + candidate;

                // 1. Check classpath (target/classes)
                for (String cp : new String[]{candidate, "/gui" + candidate}) {
                    InputStream is = getClass().getResourceAsStream(cp);
                    if (is != null) {
                        try (InputStream stream = is) {
                            Image img = new Image(stream);
                            if (!img.isError()) return img;
                        } catch (java.io.IOException ex) {
                            return null;
                        }
                    }
                }

                // 2. Check source folder directly on disk
                for (String root : new String[]{"src/main/resources", "Cafe-GUI/src/main/resources"}) {
                    for (String sub : new String[]{candidate, "/gui" + candidate}) {
                        File f = new File(root + sub);
                        if (f.exists()) {
                            Image img = new Image(f.toURI().toString());
                            if (!img.isError()) return img;
                        }
                    }
                }
            }
        }
        return null;
    }

    private void addProduct(Product p) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Customize " + p.name());
        ComboBox<String> size = new ComboBox<>(FXCollections.observableArrayList("S", "M", "L"));
        size.setValue("M");
        ComboBox<Integer> sugar = new ComboBox<>(FXCollections.observableArrayList(0, 30, 50, 70, 100));
        sugar.setValue(100);
        ComboBox<Integer> ice = new ComboBox<>(FXCollections.observableArrayList(0, 30, 50, 70, 100));
        ice.setValue(100);
        Label sizeHelp = new Label("S: 70%  |  M: base price  |  L: 130%");
        sizeHelp.getStyleClass().add("muted");
        Spinner<Integer> quantity = new Spinner<>(1, 99, 1);
        quantity.setEditable(true);
        quantity.setPrefWidth(100);
        VBox toppingsBox = new VBox(5);
        List<CheckBox> checks = new ArrayList<>();
        Map<CheckBox, Topping> choices = new HashMap<>();
        for (Topping t : service.getToppings()) {
            if (!t.active()) continue;
            CheckBox cb = new CheckBox(t.name() + " (+" + Fmt.money(t.price()) + ")");
            cb.setWrapText(true);
            cb.setMaxWidth(Double.MAX_VALUE);
            checks.add(cb);
            choices.put(cb, t);
            toppingsBox.getChildren().add(cb);
        }
        GridPane form = new GridPane();
        form.setHgap(12); form.setVgap(10); form.setPadding(new Insets(14));
        form.addRow(0, new Label("Size"), size);
        form.addRow(1, new Label("Sugar %"), sugar);
        form.addRow(2, new Label("Ice %"), ice);
        form.addRow(3, new Label("Quantity"), quantity);
        Label toppingsLabel = new Label("Toppings");
        ScrollPane toppingScroll = new ScrollPane(toppingsBox);
        toppingScroll.setFitToWidth(true);
        toppingScroll.setPrefViewportWidth(340);
        toppingScroll.setPrefViewportHeight(250);
        VBox content = new VBox(12, form, sizeHelp, toppingsLabel, toppingScroll);
        content.setPadding(new Insets(6));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(460, 620);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            List<OrderDetailTopping> selected = new ArrayList<>();
            for (CheckBox cb : checks) {
                if (cb.isSelected()) {
                    Topping t = choices.get(cb);
                    selected.add(new OrderDetailTopping(t.id(), t.name(), t.price()));
                }
            }
            int amount;
            try {
                amount = Integer.parseInt(quantity.getEditor().getText().trim());
                if (amount < 1 || amount > 99) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.ERROR, "Quantity must be between 1 and 99.").showAndWait();
                return;
            }
            OrderLine added = new OrderLine(p, amount, size.getValue(), sugar.getValue(), ice.getValue(), selected);
            for (OrderLine line : lines) {
                if (line.sameOptions(added)) {
                    line.setQuantity(Math.addExact(line.getQuantity(), amount));
                    list.refresh();
                    refreshTotal();
                    return;
                }
            }
            lines.add(added);
            refreshTotal();
        });
    }

    private boolean confirmReceipt(List<OrderLine> items, Customer customer,
                                   long payable, int pointsUsed, String paymentMethod) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Confirm invoice");
        dialog.setHeaderText("Review your order before payment");

        StringBuilder receipt = new StringBuilder();
        receipt.append("COFFEE - ORDER RECEIPT\n");
        receipt.append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))).append("\n");
        receipt.append("Customer: ").append(customer == null ? "Walk-in customer" : customer.fullName()).append("\n");
        receipt.append("Payment method: ").append(paymentMethod).append("\n");
        receipt.append("------------------------------------\n");
        for (OrderLine item : items) {
            receipt.append(item.getProduct().name()).append(" (Size ").append(item.getSize()).append(")\n");
            receipt.append("  ").append(item.getSugarLevel()).append("% sugar, ")
                    .append(item.getIceLevel()).append("% ice\n");
            for (OrderDetailTopping topping : item.getToppings()) {
                receipt.append("  + ").append(topping.name()).append(" (" )
                        .append(Fmt.money(topping.price())).append(")\n");
            }
            receipt.append("  ").append(item.getQuantity()).append(" x ")
                    .append(Fmt.money(item.getUnitPrice())).append(" = ")
                    .append(Fmt.money(item.getSubtotal())).append("\n");
        }
        receipt.append("------------------------------------\n");
        receipt.append("Points redeemed: ").append(pointsUsed).append("\n");
        receipt.append("TOTAL: ").append(Fmt.money(payable));

        TextArea preview = new TextArea(receipt.toString());
        preview.setEditable(false);
        preview.setWrapText(true);
        preview.setPrefSize(480, 340);
        dialog.getDialogPane().setContent(preview);
        ButtonType confirm = new ButtonType("Confirm payment", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirm, ButtonType.CANCEL);
        ButtonType choice = dialog.showAndWait().orElse(ButtonType.CANCEL);
        return choice == confirm;
    }

    private void changeQty(int delta) {
        OrderLine l = list.getSelectionModel().getSelectedItem();
        if (l == null) return;
        int q = l.getQuantity() + delta;
        if (q <= 0) lines.remove(l);
        else l.setQuantity(q);
        list.refresh();
        refreshTotal();
    }

    private void refreshTotal() {
        long sum = lines.stream().mapToLong(OrderLine::getSubtotal).sum();
        total.setText("Total: " + Fmt.money(sum));
    }
}
