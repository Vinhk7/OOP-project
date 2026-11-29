package com.cafe.gui.views;

import com.cafe.gui.Ui;
import com.cafe.gui.model.Customer;
import com.cafe.gui.service.AppService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Customer records and loyalty points for the admin screen. */
public class CustomersView extends VBox {
    private final AppService service;
    private final TableView<Customer> table = new TableView<>();

    public CustomersView(AppService service) {
        super(12);
        this.service = service;

        Button add = new Button("Add customer");
        add.getStyleClass().add("primary");
        add.setOnAction(e -> openDialog(null));
        Button edit = new Button("Edit selected");
        edit.setOnAction(e -> {
            Customer customer = table.getSelectionModel().getSelectedItem();
            if (customer == null) Ui.info("Please select a customer.");
            else openDialog(customer);
        });
        Button delete = new Button("Delete selected");
        delete.getStyleClass().add("danger");
        delete.setOnAction(e -> {
            Customer customer = table.getSelectionModel().getSelectedItem();
            if (customer == null) { Ui.info("Please select a customer."); return; }
            if (Ui.confirm("Delete customer " + customer.fullName() + "?")) {
                if (!service.deleteCustomer(customer.id())) Ui.error("Customer is used in order history.");
                load();
            }
        });
        table.getColumns().addAll(
                Ui.<Customer>col("Name", Customer::fullName),
                Ui.<Customer>col("Phone", Customer::phone),
                Ui.<Customer>col("Points", c -> String.valueOf(c.points())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setRowFactory(tv -> {
            TableRow<Customer> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) openDialog(row.getItem());
            });
            return row;
        });
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().addAll(new HBox(10, add, edit, delete), table);
        load();
    }

    private void load() {
        table.setItems(FXCollections.observableArrayList(service.getCustomers()));
    }

    private void openDialog(Customer existing) {
        boolean adding = existing == null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(adding ? "Add customer" : "Edit customer");
        TextField name = new TextField(adding ? "" : existing.fullName());
        TextField phone = new TextField(adding ? "" : existing.phone());
        TextField points = new TextField(adding ? "0" : String.valueOf(existing.points()));
        points.setDisable(adding);
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(12));
        form.addRow(0, new Label("Full name"), name);
        form.addRow(1, new Label("Phone"), phone);
        if (!adding) form.addRow(2, new Label("Loyalty points"), points);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            boolean success;
            if (adding) {
                success = service.addCustomer(name.getText().trim(), phone.getText().trim());
            } else {
                try {
                    int value = Integer.parseInt(points.getText().trim());
                    success = service.updateCustomer(existing.id(), name.getText().trim(), phone.getText().trim(), value);
                } catch (NumberFormatException ex) {
                    Ui.error("Please enter a valid number of loyalty points.");
                    return;
                }
            }
            if (!success) Ui.error("Enter a name, a unique 9-11 digit phone number and non-negative points.");
            else load();
        });
    }
}
