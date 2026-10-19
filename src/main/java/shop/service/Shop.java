package shop.service;

import bank.model.Account;
import bank.model.AccountType;
import bank.model.Address;
import bank.model.Customer;
import bank.model.InsufficientFundsException;
import bank.model.Money;
import bank.model.NotFoundException;
import bank.model.ValidationException;
import bank.security.UserDirectory;
import bank.service.Bank;
import com.fasterxml.jackson.annotation.JsonIgnore;
import shop.model.Basket;
import shop.model.Category;
import shop.model.InsufficientStockException;
import shop.model.Order;
import shop.model.Product;
import shop.model.Receipt;
import shop.model.ShopRole;
import shop.model.ShopUser;
import shop.model.Supplier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The whole shop: products, suppliers, stock orders, customers and their purchases, plus the bank that
 * holds every account involved. All the shop's business rules live here, never in the user interface.
 *
 * <p>Money rules:
 * <ul>
 *   <li>A customer pays from their current account, and a purchase is refused if its balance is too low.</li>
 *   <li>The shop pays suppliers from its own current account, only while that account can cover the order.</li>
 * </ul>
 */
public class Shop {

    public static final String ONLINE_BRANCH = "20-00-00";
    public static final int MIN_PASSWORD_LENGTH = UserDirectory.MIN_PASSWORD_LENGTH;

    private String name = "Demo Supermarket";
    private final Bank bank = new Bank("Shop Bank");
    private final List<Product> products = new ArrayList<>();
    private final List<Supplier> suppliers = new ArrayList<>();
    private final List<Order> orders = new ArrayList<>();
    private final List<Receipt> receipts = new ArrayList<>();
    private final List<ShopUser> users = new ArrayList<>();
    private String shopCustomerId;
    private String shopAccountNumber;
    private int nextProductId = 1;
    private int nextSupplierId = 1;
    private int nextOrderId = 1;
    private int nextReceiptId = 1;

    public Shop() {
        // the bank always has the online branch and the shop's own account
        bank.addBranch(ONLINE_BRANCH, "Online", "-", "24 hours", Address.empty());
        Customer shopHolder = bank.addBusinessCustomer(name, Address.empty());
        shopCustomerId = shopHolder.getId();
        shopAccountNumber = bank.openAccount(shopHolder.getId(), AccountType.CURRENT, ONLINE_BRANCH,
                Money.ZERO, false).getAccountNumber();
        // supplier payments are business payments, not cash, so the personal daily cash limit does not apply
        ((bank.model.CurrentAccount) shopAccount()).setDailyWithdrawalLimit(Money.of("1000000"));
    }

    // ---------- Basics ----------

    public String getName() {
        return name;
    }

    public Bank bank() {
        return bank;
    }

    /** Replaces the clock, so tests can control "today". */
    public void useClock(Clock clock) {
        bank.useClock(clock);
    }

    @JsonIgnore
    public LocalDate today() {
        return bank.today();
    }

    public Account shopAccount() {
        return bank.account(shopAccountNumber);
    }

    // ---------- Accounts and sign-in ----------

    public boolean hasOwner() {
        return users.stream().anyMatch(ShopUser::isOwner);
    }

    public ShopUser createOwner(String username, char[] password) {
        if (hasOwner()) {
            throw new ValidationException("The shop already has an owner.");
        }
        return addUser(username, password, ShopRole.OWNER, null);
    }

    /** Registers a customer: creates their shop login, their bank record and a current account. */
    public ShopUser registerCustomer(String username, char[] password, String firstName, String surname,
                                     LocalDate dateOfBirth, Address address) {
        checkNewLogin(username, password);
        Customer customer = bank.addCustomer(firstName, surname, dateOfBirth, address);
        bank.openAccount(customer.getId(), AccountType.CURRENT, ONLINE_BRANCH, Money.ZERO, false);
        return addUser(username, password, ShopRole.CUSTOMER, customer.getId());
    }

    public Optional<ShopUser> authenticate(String username, char[] password) {
        if (username == null || password == null) {
            return Optional.empty();
        }
        Optional<ShopUser> user = findUser(username);
        return user.isPresent() && user.get().passwordMatches(password) ? user : Optional.empty();
    }

    public Customer customerOf(ShopUser user) {
        if (user.getBankCustomerId() == null) {
            throw new ValidationException(user.getUsername() + " has no bank record.");
        }
        return bank.customer(user.getBankCustomerId());
    }

    public Account currentAccountOf(ShopUser user) {
        return customerOf(user).accounts().stream().filter(a -> a.type() == AccountType.CURRENT).findFirst()
                .orElseThrow(() -> new NotFoundException("No current account for " + user.getUsername() + "."));
    }

    public List<ShopUser> customers() {
        List<ShopUser> list = new ArrayList<>();
        for (ShopUser user : users) {
            if (!user.isOwner()) {
                list.add(user);
            }
        }
        return list;
    }

    private ShopUser addUser(String username, char[] password, ShopRole role, String bankCustomerId) {
        checkNewLogin(username, password);
        ShopUser user = new ShopUser(username.trim().toLowerCase(Locale.ROOT), password, role, bankCustomerId);
        users.add(user);
        return user;
    }

    private void checkNewLogin(String username, char[] password) {
        String name = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (name.length() < 3) {
            throw new ValidationException("The username must be at least 3 characters.");
        }
        if (findUser(name).isPresent()) {
            throw new ValidationException("That username is already taken.");
        }
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("The password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
    }

    private Optional<ShopUser> findUser(String username) {
        String name = username.trim().toLowerCase(Locale.ROOT);
        return users.stream().filter(u -> u.getUsername().equals(name)).findFirst();
    }

    // ---------- Suppliers ----------

    public List<Supplier> suppliers() {
        return Collections.unmodifiableList(suppliers);
    }

    public Supplier addSupplier(Supplier supplier) {
        supplier.assignId(nextSupplierId++);
        suppliers.add(supplier);
        return supplier;
    }

    public Supplier supplier(int id) {
        return suppliers.stream().filter(s -> s.getId() == id).findFirst()
                .orElseThrow(() -> new NotFoundException("No supplier with id " + id + "."));
    }

    public void removeSupplier(int id) {
        Supplier supplier = supplier(id);
        for (Product product : products) {
            if (product.getSupplierId() == id) {
                throw new ValidationException(supplier.getName() + " still supplies " + product.getName() + ".");
            }
        }
        suppliers.remove(supplier);
    }

    // ---------- Products ----------

    public List<Product> products() {
        return Collections.unmodifiableList(products);
    }

    public Product addProduct(Product product) {
        supplier(product.getSupplierId());          // must be a known supplier
        product.assignId(nextProductId++);
        products.add(product);
        return product;
    }

    public Product product(int id) {
        return products.stream().filter(p -> p.getId() == id).findFirst()
                .orElseThrow(() -> new NotFoundException("No product with id " + id + "."));
    }

    public void removeProduct(int id) {
        Product product = product(id);
        for (Order order : orders) {
            if (!order.isDelivered() && order.getProductId() == id) {
                throw new ValidationException("An order for " + product.getName() + " is still on its way.");
            }
        }
        products.remove(product);
    }

    /** Products whose name or description contains the text, optionally limited to one category. */
    public List<Product> search(String query, Category category) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Product> found = new ArrayList<>();
        for (Product product : products) {
            boolean matches = q.isEmpty() || product.getName().toLowerCase(Locale.ROOT).contains(q)
                    || product.getDescription().toLowerCase(Locale.ROOT).contains(q);
            if (matches && (category == null || product.category() == category)) {
                found.add(product);
            }
        }
        return found;
    }

    /** Products below their minimum stock level. */
    public List<Product> lowStock() {
        List<Product> low = new ArrayList<>();
        for (Product product : products) {
            if (product.needsReorder()) {
                low.add(product);
            }
        }
        return low;
    }

    // ---------- Stock orders ----------

    public List<Order> orders() {
        return Collections.unmodifiableList(orders);
    }

    /** Units already ordered but not yet delivered. */
    public int onOrder(int productId) {
        int total = 0;
        for (Order order : orders) {
            if (!order.isDelivered() && order.getProductId() == productId) {
                total += order.getQuantity();
            }
        }
        return total;
    }

    /**
     * Orders stock from the product's supplier and pays for it (goods plus delivery) from the shop account.
     * The order may not take stock above the product's maximum level, and the shop only pays when its
     * account holds enough money.
     */
    public Order placeOrder(int productId, int quantity) {
        Product product = product(productId);
        Supplier supplier = supplier(product.getSupplierId());
        if (quantity <= 0) {
            throw new ValidationException("The quantity must be at least 1.");
        }
        int room = product.getMaxStock() - product.getStock() - onOrder(productId);
        if (quantity > room) {
            throw new ValidationException("Ordering " + quantity + " would go above the maximum stock of "
                    + product.getMaxStock() + ". You can order up to " + Math.max(room, 0) + ".");
        }
        Order order = new Order(nextOrderId, product, supplier, quantity, today());
        Account account = shopAccount();
        if (account.getBalance().signum() <= 0 || account.getBalance().compareTo(order.total()) < 0) {
            throw new InsufficientFundsException("The shop account holds " + Money.format(account.getBalance())
                    + " but the order costs " + Money.format(order.total()) + ".");
        }
        account.withdraw(order.total(), today(), "Order " + order.getId() + ": " + supplier.getName());
        nextOrderId++;
        orders.add(order);
        return order;
    }

    /** Adds the stock from every order whose delivery date has arrived. Returns the orders delivered. */
    public List<Order> receiveDueOrders() {
        List<Order> delivered = new ArrayList<>();
        for (Order order : orders) {
            if (!order.isDelivered() && !order.getExpectedOn().isAfter(today())) {
                product(order.getProductId()).addStock(order.getQuantity());
                order.markDelivered();
                delivered.add(order);
            }
        }
        return delivered;
    }

    // ---------- Wish list and basket ----------

    public List<Product> wishlist(ShopUser user) {
        List<Product> list = new ArrayList<>();
        for (int id : user.wishlist()) {
            products.stream().filter(p -> p.getId() == id).findFirst().ifPresent(list::add);
        }
        return list;
    }

    public void addToWishlist(ShopUser user, int productId) {
        product(productId);
        user.addToWishlist(productId);
    }

    /** Moves a wish-list item into the basket (one unit). */
    public void moveWishlistToBasket(ShopUser user, Basket basket, int productId) {
        product(productId);
        basket.add(productId, 1);
        user.removeFromWishlist(productId);
    }

    // ---------- Checkout ----------

    public BigDecimal basketTotal(Basket basket) {
        BigDecimal total = Money.ZERO;
        for (var line : basket.lines().entrySet()) {
            total = total.add(product(line.getKey()).priceIncVat().multiply(BigDecimal.valueOf(line.getValue())));
        }
        return Money.round(total);
    }

    /**
     * Buys everything in the basket. Every check happens before anything changes: items must exist, be
     * in date and in stock, and the customer's current account must hold enough money. Then the payment is
     * moved to the shop account, the stock is reduced and a receipt is kept.
     */
    public Receipt checkout(ShopUser customer, Basket basket) {
        if (basket.isEmpty()) {
            throw new ValidationException("The basket is empty.");
        }
        LocalDate today = today();
        List<Receipt.Line> lines = new ArrayList<>();
        for (var entry : basket.lines().entrySet()) {
            Product product = product(entry.getKey());
            int quantity = entry.getValue();
            if (!product.isSellableOn(today)) {
                throw new ValidationException(product.getName() + " is out of date and can no longer be sold.");
            }
            if (quantity > product.getStock()) {
                throw new InsufficientStockException("Only " + product.getStock() + " of " + product.getName()
                        + " in stock, but " + quantity + " are in the basket.");
            }
            lines.add(new Receipt.Line(product.getId(), product.getName(), quantity, product.priceIncVat(),
                    product.vatPerUnit()));
        }
        Account payer = currentAccountOf(customer);
        BigDecimal total = Money.ZERO;
        for (Receipt.Line line : lines) {
            total = total.add(line.lineTotal());
        }
        if (payer.getBalance().compareTo(total) < 0) {
            throw new InsufficientFundsException("Payment refused: your current account holds "
                    + Money.format(payer.getBalance()) + " but the basket costs " + Money.format(total) + ".");
        }

        Receipt receipt = new Receipt(nextReceiptId, customer.getUsername(), today, payer.getAccountNumber(), lines);
        bank.transfer(payer.getAccountNumber(), shopAccountNumber, total, receipt.reference());
        for (Receipt.Line line : lines) {
            product(line.productId()).removeStock(line.quantity());
        }
        nextReceiptId++;
        receipts.add(receipt);
        bank.audit(customer.getUsername(), "Bought " + lines.size() + " item line(s) for " + Money.format(total)
                + " (receipt " + receipt.reference() + ")");
        basket.clear();
        return receipt;
    }

    public List<Receipt> receiptsFor(ShopUser customer) {
        List<Receipt> list = new ArrayList<>();
        for (Receipt receipt : receipts) {
            if (receipt.getUsername().equals(customer.getUsername())) {
                list.add(receipt);
            }
        }
        return list;
    }

    public List<Receipt> receipts() {
        return Collections.unmodifiableList(receipts);
    }

    /** Units and revenue for one product name across all receipts. */
    public record ProductSales(String name, int units, BigDecimal revenue) {
    }

    /** The best-selling products by units sold, most first. */
    public List<ProductSales> topSellers(int limit) {
        java.util.Map<String, int[]> units = new java.util.LinkedHashMap<>();
        java.util.Map<String, BigDecimal> revenue = new java.util.LinkedHashMap<>();
        for (Receipt receipt : receipts) {
            for (Receipt.Line line : receipt.lines()) {
                units.computeIfAbsent(line.name(), k -> new int[1])[0] += line.quantity();
                revenue.merge(line.name(), line.lineTotal(), BigDecimal::add);
            }
        }
        List<ProductSales> list = new ArrayList<>();
        for (var entry : units.entrySet()) {
            list.add(new ProductSales(entry.getKey(), entry.getValue()[0], revenue.get(entry.getKey())));
        }
        list.sort((a, b) -> b.units() != a.units() ? Integer.compare(b.units(), a.units())
                : b.revenue().compareTo(a.revenue()));
        return list.size() > limit ? new ArrayList<>(list.subList(0, limit)) : list;
    }

    /** What the stock on the shelves cost the shop. */
    public BigDecimal stockValueAtCost() {
        BigDecimal total = Money.ZERO;
        for (Product product : products) {
            total = total.add(product.getCostPrice().multiply(BigDecimal.valueOf(product.getStock())));
        }
        return Money.round(total);
    }

    public int unitsSold() {
        int total = 0;
        for (Receipt receipt : receipts) {
            for (Receipt.Line line : receipt.lines()) {
                total += line.quantity();
            }
        }
        return total;
    }

    public BigDecimal salesTotal() {
        BigDecimal total = Money.ZERO;
        for (Receipt receipt : receipts) {
            total = total.add(receipt.total());
        }
        return total;
    }
}
