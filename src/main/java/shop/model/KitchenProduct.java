package shop.model;

import bank.model.ValidationException;

import java.math.BigDecimal;

/**
 * Kitchenware. It is an electrical product (a kettle has a guarantee), but crockery has none, so a
 * guarantee of zero months is allowed. It also records what the item is made of.
 */
public class KitchenProduct extends ElectricalProduct {

    private String material;

    protected KitchenProduct() {
        // for JSON
    }

    public KitchenProduct(String name, String description, int supplierId, BigDecimal costPrice,
                          BigDecimal priceExVat, int stock, int minStock, int maxStock,
                          int guaranteeMonths, String material) {
        super(name, description, supplierId, costPrice, priceExVat, stock, minStock, maxStock, guaranteeMonths);
        setMaterial(material);
    }

    public void setMaterial(String material) {
        if (material == null || material.isBlank()) {
            throw new ValidationException("The material is required for kitchenware.");
        }
        this.material = material.trim();
    }

    public String getMaterial() {
        return material;
    }

    @Override
    public Category category() {
        return Category.KITCHEN;
    }

    @Override
    public String details() {
        return material + (getGuaranteeMonths() > 0 ? ", " + super.details() : ", no guarantee");
    }
}
