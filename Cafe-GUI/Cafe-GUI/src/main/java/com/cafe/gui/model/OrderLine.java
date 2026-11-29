package com.cafe.gui.model;

import java.util.ArrayList;
import java.util.List;

public class OrderLine {
    private final Product product;
    private int quantity;
    private final String size;
    private final int sugarLevel;
    private final int iceLevel;
    private final List<OrderDetailTopping> toppings;
    private final long priceAtPurchase;

    public OrderLine(Product product, int quantity) {
        this(product, quantity, "S", 100, 100, List.of());
    }

    public OrderLine(Product product, int quantity, String size,
                     int sugarLevel, int iceLevel, List<OrderDetailTopping> toppings) {
        if (quantity < 1) throw new IllegalArgumentException("Quantity must be positive");
        this.product = product;
        this.quantity = quantity;
        this.size = size;
        this.sugarLevel = sugarLevel;
        this.iceLevel = iceLevel;
        this.toppings = List.copyOf(toppings);
        // The POS uses 70%, 100% and 130% of the base price for S, M and L.
        if (!"S".equals(size) && !"M".equals(size) && !"L".equals(size)) {
            throw new IllegalArgumentException("Invalid drink size");
        }
        if (sugarLevel < 0 || sugarLevel > 100 || iceLevel < 0 || iceLevel > 100) {
            throw new IllegalArgumentException("Invalid sugar or ice level");
        }
        int percent = "S".equals(size) ? 70 : "L".equals(size) ? 130 : 100;
        this.priceAtPurchase = Math.multiplyExact(product.price(), percent) / 100;
    }

    public OrderLine(OrderLine other) {
        this.product = other.product;
        this.quantity = other.quantity;
        this.size = other.size;
        this.sugarLevel = other.sugarLevel;
        this.iceLevel = other.iceLevel;
        this.toppings = other.toppings;
        this.priceAtPurchase = other.priceAtPurchase;
    }

    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int q) {
        if (q < 1) throw new IllegalArgumentException("Quantity must be positive");
        quantity = q;
    }
    public String getSize() { return size; }
    public int getSugarLevel() { return sugarLevel; }
    public int getIceLevel() { return iceLevel; }
    public List<OrderDetailTopping> getToppings() { return toppings; }
    public long getPriceAtPurchase() { return priceAtPurchase; }
    public long getUnitPrice() {
        long total = priceAtPurchase;
        for (OrderDetailTopping t : toppings) total = Math.addExact(total, t.price());
        return total;
    }
    public long getSubtotal() { return Math.multiplyExact(getUnitPrice(), quantity); }
    public OrderDetail toDetail() {
        return new OrderDetail(product.id(), product.name(), size, sugarLevel,
                iceLevel, quantity, priceAtPurchase, toppings);
    }
    public boolean sameOptions(OrderLine other) {
        return product.id() == other.product.id() && size.equals(other.size)
                && sugarLevel == other.sugarLevel && iceLevel == other.iceLevel
                && toppings.equals(other.toppings);
    }
}
