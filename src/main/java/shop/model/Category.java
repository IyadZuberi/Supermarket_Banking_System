package shop.model;

/** Product categories. Each has its own product class with category-specific details. */
public enum Category {
    FOOD("Food"),
    ELECTRICAL("Electrical"),
    KITCHEN("Kitchen");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
