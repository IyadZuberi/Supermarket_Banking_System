package shop.model;

import bank.model.Money;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A stock order placed with a supplier. It arrives a couple of days later and then restocks the shelves. */
public class Order {

    public static final BigDecimal DELIVERY_CHARGE = Money.of("1.50");
    public static final int DELIVERY_DAYS = 2;

    private int id;
    private int productId;
    private String productName;
    private int supplierId;
    private String supplierName;
    private int quantity;
    private BigDecimal unitCost;
    private LocalDate placedOn;
    private LocalDate expectedOn;
    private boolean delivered;

    protected Order() {
        // for JSON
    }

    public Order(int id, Product product, Supplier supplier, int quantity, LocalDate placedOn) {
        this.id = id;
        this.productId = product.getId();
        this.productName = product.getName();
        this.supplierId = supplier.getId();
        this.supplierName = supplier.getName();
        this.quantity = quantity;
        this.unitCost = product.getCostPrice();
        this.placedOn = placedOn;
        this.expectedOn = placedOn.plusDays(DELIVERY_DAYS);
    }

    public int getId() {
        return id;
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public LocalDate getPlacedOn() {
        return placedOn;
    }

    public LocalDate getExpectedOn() {
        return expectedOn;
    }

    public boolean isDelivered() {
        return delivered;
    }

    public void markDelivered() {
        delivered = true;
    }

    /** Cost of the goods, before delivery. */
    public BigDecimal subtotal() {
        return Money.round(unitCost.multiply(BigDecimal.valueOf(quantity)));
    }

    /** Goods plus the delivery charge. */
    public BigDecimal total() {
        return subtotal().add(DELIVERY_CHARGE);
    }
}
