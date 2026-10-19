package shop.model;

import bank.model.Money;
import bank.model.ValidationException;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Something the shop sells. The base class holds what every product has (price, stock levels, supplier);
 * the subclasses add what is specific to food, electrical goods and kitchenware.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
    @JsonSubTypes.Type(value = FoodProduct.class, name = "FOOD"),
    @JsonSubTypes.Type(value = ElectricalProduct.class, name = "ELECTRICAL"),
    @JsonSubTypes.Type(value = KitchenProduct.class, name = "KITCHEN")
})
public abstract class Product {

    public static final BigDecimal STANDARD_VAT = new BigDecimal("0.20");

    private int id;
    private String name;
    private String description;
    private int supplierId;
    private BigDecimal costPrice;
    private BigDecimal priceExVat;
    private int stock;
    private int minStock;
    private int maxStock;
    private int discountPercent;
    private String imageFile;

    protected Product() {
        // for JSON
    }

    protected Product(String name, String description, int supplierId, BigDecimal costPrice,
                      BigDecimal priceExVat, int stock, int minStock, int maxStock) {
        setCommon(name, description, supplierId, costPrice, priceExVat, minStock, maxStock);
        if (stock < 0) {
            throw new ValidationException("Stock cannot be negative.");
        }
        this.stock = stock;
    }

    // ---------- Category-specific parts ----------

    public abstract Category category();

    /** VAT rate as a fraction, for example 0.20 for 20%. */
    public abstract BigDecimal vatRate();

    /** A short line of category-specific details for the product list. */
    public abstract String details();

    /** Whether the product may be sold on the given day. Food, for instance, expires. */
    public boolean isSellableOn(LocalDate day) {
        return true;
    }

    // ---------- Shared behaviour ----------

    public int getId() {
        return id;
    }

    /** Called once by the shop when the product is added. */
    public void assignId(int newId) {
        if (id != 0) {
            throw new IllegalStateException("This product already has an id.");
        }
        id = newId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public BigDecimal getPriceExVat() {
        return priceExVat;
    }

    public int getStock() {
        return stock;
    }

    public int getMinStock() {
        return minStock;
    }

    public int getMaxStock() {
        return maxStock;
    }

    /** The price before VAT after any sale discount. */
    public BigDecimal salePriceExVat() {
        return Money.round(priceExVat.multiply(BigDecimal.valueOf(100 - discountPercent))
                .divide(BigDecimal.valueOf(100), 4, java.math.RoundingMode.HALF_EVEN));
    }

    /** The price a customer pays, with VAT and after any sale discount. */
    public BigDecimal priceIncVat() {
        return Money.round(salePriceExVat().multiply(BigDecimal.ONE.add(vatRate())));
    }

    /** The normal price with VAT, ignoring any sale. */
    public BigDecimal listPriceIncVat() {
        return Money.round(priceExVat.multiply(BigDecimal.ONE.add(vatRate())));
    }

    public BigDecimal vatPerUnit() {
        return priceIncVat().subtract(salePriceExVat());
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    public boolean onSale() {
        return discountPercent > 0;
    }

    /** Puts the product on sale. Zero removes the sale. */
    public void setDiscountPercent(int percent) {
        if (percent < 0 || percent > 90) {
            throw new ValidationException("A discount must be between 0% and 90%.");
        }
        this.discountPercent = percent;
    }

    /** File name of the owner's own picture, kept in the shop's images folder. Null means use the drawn picture. */
    public String getImageFile() {
        return imageFile;
    }

    public void setImageFile(String imageFile) {
        this.imageFile = imageFile == null || imageFile.isBlank() ? null : imageFile.trim();
    }

    /** True when stock has fallen below the minimum level set by the owner. */
    public boolean needsReorder() {
        return stock < minStock;
    }

    /** How many units would bring the stock back up to its maximum level. */
    public int recommendedOrder() {
        return Math.max(0, maxStock - stock);
    }

    public void addStock(int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("The quantity must be at least 1.");
        }
        stock += quantity;
    }

    public void removeStock(int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("The quantity must be at least 1.");
        }
        if (quantity > stock) {
            throw new InsufficientStockException("Only " + stock + " of " + name + " in stock.");
        }
        stock -= quantity;
    }

    /** Changes the details shared by every product. Stock changes only through orders and sales. */
    public void updateCommon(String name, String description, int supplierId, BigDecimal costPrice,
                             BigDecimal priceExVat, int minStock, int maxStock) {
        setCommon(name, description, supplierId, costPrice, priceExVat, minStock, maxStock);
    }

    /** Sets the stock directly, for a stock-take correction by the owner. */
    public void setStock(int newStock) {
        if (newStock < 0) {
            throw new ValidationException("Stock cannot be negative.");
        }
        stock = newStock;
    }

    private void setCommon(String name, String description, int supplierId, BigDecimal costPrice,
                           BigDecimal priceExVat, int minStock, int maxStock) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("The product name is required.");
        }
        if (costPrice == null || costPrice.signum() < 0) {
            throw new ValidationException("The cost price cannot be negative.");
        }
        if (priceExVat == null || priceExVat.signum() <= 0) {
            throw new ValidationException("The price must be greater than zero.");
        }
        if (minStock < 0 || maxStock < 1) {
            throw new ValidationException("Stock levels cannot be negative, and the maximum must be at least 1.");
        }
        if (minStock > maxStock) {
            throw new ValidationException("The minimum stock level cannot be above the maximum.");
        }
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
        this.supplierId = supplierId;
        this.costPrice = Money.round(costPrice);
        this.priceExVat = Money.round(priceExVat);
        this.minStock = minStock;
        this.maxStock = maxStock;
    }

    @Override
    public String toString() {
        return name;
    }
}
