package shop.model;

import bank.model.ValidationException;

import java.math.BigDecimal;

/** An electrical item. It carries standard VAT and a manufacturer's guarantee. */
public class ElectricalProduct extends Product {

    private int guaranteeMonths;

    protected ElectricalProduct() {
        // for JSON
    }

    public ElectricalProduct(String name, String description, int supplierId, BigDecimal costPrice,
                             BigDecimal priceExVat, int stock, int minStock, int maxStock, int guaranteeMonths) {
        super(name, description, supplierId, costPrice, priceExVat, stock, minStock, maxStock);
        setGuaranteeMonths(guaranteeMonths);
    }

    public void setGuaranteeMonths(int guaranteeMonths) {
        if (guaranteeMonths < 0) {
            throw new ValidationException("The guarantee cannot be negative.");
        }
        this.guaranteeMonths = guaranteeMonths;
    }

    public int getGuaranteeMonths() {
        return guaranteeMonths;
    }

    @Override
    public Category category() {
        return Category.ELECTRICAL;
    }

    @Override
    public BigDecimal vatRate() {
        return STANDARD_VAT;
    }

    @Override
    public String details() {
        return guaranteeMonths + " month guarantee";
    }
}
