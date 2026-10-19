package shop.model;

import bank.model.ValidationException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** What a customer is about to buy: product ids with quantities. It lives only for the visit. */
public class Basket {

    private final Map<Integer, Integer> lines = new LinkedHashMap<>();

    public void add(int productId, int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("The quantity must be at least 1.");
        }
        lines.merge(productId, quantity, Integer::sum);
    }

    public void setQuantity(int productId, int quantity) {
        if (quantity <= 0) {
            lines.remove(productId);
        } else {
            lines.put(productId, quantity);
        }
    }

    public void remove(int productId) {
        lines.remove(productId);
    }

    public void clear() {
        lines.clear();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public int quantityOf(int productId) {
        return lines.getOrDefault(productId, 0);
    }

    /** Product id to quantity, in the order items were added. */
    public Map<Integer, Integer> lines() {
        return Collections.unmodifiableMap(lines);
    }
}
