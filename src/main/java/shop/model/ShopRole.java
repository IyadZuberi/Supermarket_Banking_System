package shop.model;

/** Who is using the shop: the owner runs it, customers buy from it. */
public enum ShopRole {
    OWNER("Owner"),
    CUSTOMER("Customer");

    private final String label;

    ShopRole(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
