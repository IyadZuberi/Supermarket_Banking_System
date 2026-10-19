package shop.model;

import bank.security.PasswordHasher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A shop login. Only a salted password hash is stored. Customers are linked to a bank customer record and
 * keep their wish list here, so it survives between visits.
 */
public class ShopUser {

    private String username;
    private String salt;
    private String hash;
    private int iterations;
    private ShopRole role;
    private String bankCustomerId;
    private final List<Integer> wishlist = new ArrayList<>();

    protected ShopUser() {
        // for JSON
    }

    public ShopUser(String username, char[] password, ShopRole role, String bankCustomerId) {
        this.username = username;
        this.role = role;
        this.bankCustomerId = bankCustomerId;
        this.salt = PasswordHasher.newSalt();
        this.iterations = PasswordHasher.ITERATIONS;
        this.hash = PasswordHasher.hash(password, salt, iterations);
    }

    public String getUsername() {
        return username;
    }

    public ShopRole getRole() {
        return role;
    }

    public boolean isOwner() {
        return role == ShopRole.OWNER;
    }

    public String getBankCustomerId() {
        return bankCustomerId;
    }

    public boolean passwordMatches(char[] password) {
        return PasswordHasher.matches(password, salt, iterations, hash);
    }

    public List<Integer> wishlist() {
        return Collections.unmodifiableList(wishlist);
    }

    public void addToWishlist(int productId) {
        if (!wishlist.contains(productId)) {
            wishlist.add(productId);
        }
    }

    public void removeFromWishlist(int productId) {
        wishlist.remove(Integer.valueOf(productId));
    }

    @Override
    public String toString() {
        return username;
    }
}
