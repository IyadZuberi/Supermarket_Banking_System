package shop.model;

import bank.model.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Food. Basic food carries no VAT; luxury food is charged at the standard rate. Food has a use-by date
 * and a sold-by date, and cannot be sold once its sold-by date has passed.
 */
public class FoodProduct extends Product {

    /** Weight bands used on the shelf label. */
    public enum WeightClass {
        LIGHT, MEDIUM, HEAVY
    }

    private int weightGrams;
    private LocalDate useBy;
    private LocalDate soldBy;
    private boolean luxury;

    protected FoodProduct() {
        // for JSON
    }

    public FoodProduct(String name, String description, int supplierId, BigDecimal costPrice,
                       BigDecimal priceExVat, int stock, int minStock, int maxStock,
                       int weightGrams, LocalDate useBy, LocalDate soldBy, boolean luxury) {
        super(name, description, supplierId, costPrice, priceExVat, stock, minStock, maxStock);
        setFoodDetails(weightGrams, useBy, soldBy, luxury);
    }

    public void setFoodDetails(int weightGrams, LocalDate useBy, LocalDate soldBy, boolean luxury) {
        if (weightGrams <= 0) {
            throw new ValidationException("The weight must be greater than zero.");
        }
        if (useBy == null || soldBy == null) {
            throw new ValidationException("Food needs a use-by date and a sold-by date.");
        }
        if (soldBy.isAfter(useBy)) {
            throw new ValidationException("The sold-by date cannot be after the use-by date.");
        }
        this.weightGrams = weightGrams;
        this.useBy = useBy;
        this.soldBy = soldBy;
        this.luxury = luxury;
    }

    public int getWeightGrams() {
        return weightGrams;
    }

    public LocalDate getUseBy() {
        return useBy;
    }

    public LocalDate getSoldBy() {
        return soldBy;
    }

    public boolean isLuxury() {
        return luxury;
    }

    public WeightClass weightClass() {
        if (weightGrams < 500) {
            return WeightClass.LIGHT;
        }
        return weightGrams <= 2000 ? WeightClass.MEDIUM : WeightClass.HEAVY;
    }

    @Override
    public Category category() {
        return Category.FOOD;
    }

    @Override
    public BigDecimal vatRate() {
        return luxury ? STANDARD_VAT : BigDecimal.ZERO;
    }

    @Override
    public boolean isSellableOn(LocalDate day) {
        return !day.isAfter(soldBy);
    }

    @Override
    public String details() {
        return weightGrams + " g (" + weightClass().name().toLowerCase(java.util.Locale.ROOT) + "), sell by "
                + soldBy + ", use by " + useBy + (luxury ? ", luxury" : "");
    }
}
