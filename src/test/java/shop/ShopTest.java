package shop;

import bank.model.Account;
import bank.model.Address;
import bank.model.InsufficientFundsException;
import bank.model.NotFoundException;
import bank.model.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import shop.model.Basket;
import shop.model.Category;
import shop.model.ElectricalProduct;
import shop.model.FoodProduct;
import shop.model.InsufficientStockException;
import shop.model.KitchenProduct;
import shop.model.Order;
import shop.model.Product;
import shop.model.Receipt;
import shop.model.ShopUser;
import shop.model.Supplier;
import shop.service.SalesExporter;
import shop.service.Shop;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static bank.model.Money.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopTest {

    static final LocalDate TODAY = LocalDate.of(2025, 6, 2);

    Shop shop;
    Supplier supplier;
    FoodProduct bread;
    FoodProduct chocolate;
    ElectricalProduct speaker;
    KitchenProduct kettle;
    ShopUser customer;

    static Clock clockOn(LocalDate day) {
        return Clock.fixed(day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    }

    @BeforeEach
    void setUp() {
        shop = new Shop();
        shop.useClock(clockOn(TODAY));
        supplier = shop.addSupplier(new Supplier("Test Supplies", "01234", Address.empty()));
        int s = supplier.getId();
        bread = (FoodProduct) shop.addProduct(new FoodProduct("Bread", "Loaf", s, of("0.80"), of("1.50"),
                20, 5, 40, 800, TODAY.plusDays(5), TODAY.plusDays(3), false));
        chocolate = (FoodProduct) shop.addProduct(new FoodProduct("Chocolate", "Bar", s, of("1.00"), of("2.00"),
                30, 10, 60, 200, TODAY.plusDays(100), TODAY.plusDays(90), true));
        speaker = (ElectricalProduct) shop.addProduct(new ElectricalProduct("Speaker", "Smart speaker", s,
                of("22.00"), of("39.99"), 10, 4, 20, 24));
        kettle = (KitchenProduct) shop.addProduct(new KitchenProduct("Kettle", "1.7L kettle", s,
                of("15.00"), of("30.00"), 8, 3, 15, 24, "Steel"));
        shop.bank().deposit(shop.shopAccount().getAccountNumber(), of("1000"));
        customer = shop.registerCustomer("shopper", "long password".toCharArray(), "Jo", "Bloggs",
                LocalDate.of(1990, 1, 1), Address.empty());
        shop.bank().deposit(shop.currentAccountOf(customer).getAccountNumber(), of("200"));
    }

    // ---------- Products, VAT and categories ----------

    @Test
    void vatDependsOnTheKindOfProduct() {
        assertEquals(of("1.50"), bread.priceIncVat());             // basic food: 0%
        assertEquals(of("2.40"), chocolate.priceIncVat());         // luxury food: 20%
        assertEquals(of("47.99"), speaker.priceIncVat());          // 39.99 * 1.2 = 47.988
        assertEquals(of("36.00"), kettle.priceIncVat());
        assertEquals(of("8.00"), speaker.vatPerUnit());
    }

    @Test
    void kitchenProductsAreElectricalProductsThatMayHaveNoGuarantee() {
        assertInstanceOf(ElectricalProduct.class, kettle);
        assertEquals(Category.KITCHEN, kettle.category());
        KitchenProduct plates = new KitchenProduct("Plates", "Dinner set", supplier.getId(), of("10"), of("20"),
                5, 1, 10, 0, "Porcelain");
        assertEquals("Porcelain, no guarantee", plates.details());
        assertEquals("Steel, 24 month guarantee", kettle.details());
    }

    @Test
    void foodHasWeightClassesAndDates() {
        assertEquals(FoodProduct.WeightClass.MEDIUM, bread.weightClass());
        assertEquals(FoodProduct.WeightClass.LIGHT, chocolate.weightClass());
        FoodProduct sack = new FoodProduct("Sack", "Potatoes", supplier.getId(), of("2"), of("4"), 5, 1, 10,
                5000, TODAY.plusDays(30), TODAY.plusDays(20), false);
        assertEquals(FoodProduct.WeightClass.HEAVY, sack.weightClass());
        assertTrue(bread.isSellableOn(TODAY.plusDays(3)));
        assertFalse(bread.isSellableOn(TODAY.plusDays(4)));
    }

    @Test
    void productDetailsAreValidated() {
        int s = supplier.getId();
        assertThrows(ValidationException.class, () -> new ElectricalProduct(" ", "", s, of("1"), of("2"), 1, 1, 5, 12));
        assertThrows(ValidationException.class, () -> new ElectricalProduct("X", "", s, of("-1"), of("2"), 1, 1, 5, 12));
        assertThrows(ValidationException.class, () -> new ElectricalProduct("X", "", s, of("1"), of("0"), 1, 1, 5, 12));
        assertThrows(ValidationException.class, () -> new ElectricalProduct("X", "", s, of("1"), of("2"), 1, 9, 5, 12));
        assertThrows(ValidationException.class, () -> new ElectricalProduct("X", "", s, of("1"), of("2"), -1, 1, 5, 12));
        assertThrows(ValidationException.class, () -> new FoodProduct("X", "", s, of("1"), of("2"), 1, 1, 5, 0,
                TODAY, TODAY, false));
        assertThrows(ValidationException.class, () -> new FoodProduct("X", "", s, of("1"), of("2"), 1, 1, 5, 100,
                TODAY, TODAY.plusDays(1), false));          // sold-by after use-by
        assertThrows(NotFoundException.class, () -> shop.addProduct(
                new ElectricalProduct("Y", "", 999, of("1"), of("2"), 1, 1, 5, 12)));
    }

    @Test
    void searchMatchesNameDescriptionAndCategory() {
        assertEquals(1, shop.search("bread", null).size());
        assertEquals(1, shop.search("smart", null).size());
        assertEquals(4, shop.search("", null).size());
        assertEquals(2, shop.search("", Category.FOOD).size());
        assertEquals(1, shop.search("kettle", Category.KITCHEN).size());
        assertEquals(0, shop.search("kettle", Category.FOOD).size());
    }

    // ---------- Stock levels ----------

    @Test
    void reorderIsFlaggedBelowTheMinimumAndRecommendsTheTopUp() {
        assertFalse(bread.needsReorder());
        bread.removeStock(16);                       // 4 left, minimum is 5
        assertTrue(bread.needsReorder());
        assertEquals(36, bread.recommendedOrder());  // up to the maximum of 40
        assertEquals(List.of(bread), shop.lowStock());
    }

    @Test
    void stockCannotGoNegative() {
        assertThrows(InsufficientStockException.class, () -> bread.removeStock(21));
        assertThrows(ValidationException.class, () -> bread.removeStock(0));
        assertEquals(20, bread.getStock());
    }

    // ---------- Orders to suppliers ----------

    @Test
    void orderingPaysGoodsPlusDeliveryFromTheShopAccount() {
        Order order = shop.placeOrder(speaker.getId(), 5);
        assertEquals(of("110.00"), order.subtotal());
        assertEquals(of("111.50"), order.total());
        assertEquals(of("888.50"), shop.shopAccount().getBalance());
        assertEquals(TODAY.plusDays(2), order.getExpectedOn());
        assertEquals(5, shop.onOrder(speaker.getId()));
        assertTrue(shop.shopAccount().transactions().get(shop.shopAccount().transactions().size() - 1)
                .description().contains("Test Supplies"));
    }

    @Test
    void ordersArriveAfterTwoDaysAndThenRestock() {
        shop.placeOrder(speaker.getId(), 5);
        assertTrue(shop.receiveDueOrders().isEmpty());
        assertEquals(10, speaker.getStock());

        shop.useClock(clockOn(TODAY.plusDays(2)));
        List<Order> delivered = shop.receiveDueOrders();
        assertEquals(1, delivered.size());
        assertEquals(15, speaker.getStock());
        assertEquals(0, shop.onOrder(speaker.getId()));
        assertTrue(shop.receiveDueOrders().isEmpty());          // not delivered twice
        assertEquals(15, speaker.getStock());
    }

    @Test
    void anOrderCannotTakeStockAboveTheMaximumIncludingGoodsOnTheWay() {
        shop.placeOrder(speaker.getId(), 6);                     // 10 + 6 = 16 of max 20
        assertThrows(ValidationException.class, () -> shop.placeOrder(speaker.getId(), 5));
        shop.placeOrder(speaker.getId(), 4);                     // exactly the maximum
        assertThrows(ValidationException.class, () -> shop.placeOrder(speaker.getId(), 0));
    }

    @Test
    void theShopOnlyPaysSuppliersWhenItsAccountCanCoverTheOrder() {
        Account account = shop.shopAccount();
        account.withdraw(of("950"), shop.today(), "test");       // 50.00 left (not a cash withdrawal)
        assertThrows(InsufficientFundsException.class, () -> shop.placeOrder(speaker.getId(), 5));
        assertEquals(of("50.00"), account.getBalance());
        assertEquals(0, shop.onOrder(speaker.getId()));
        assertEquals(0, shop.orders().size());
        account.withdraw(of("50"), shop.today(), "test");        // empty
        assertThrows(InsufficientFundsException.class, () -> shop.placeOrder(bread.getId(), 1));
    }

    @Test
    void aProductWithAnOrderOnTheWayCannotBeRemoved() {
        shop.placeOrder(speaker.getId(), 2);
        assertThrows(ValidationException.class, () -> shop.removeProduct(speaker.getId()));
        shop.removeProduct(kettle.getId());
        assertEquals(3, shop.products().size());
    }

    @Test
    void suppliersWithProductsCannotBeRemoved() {
        assertThrows(ValidationException.class, () -> shop.removeSupplier(supplier.getId()));
    }

    // ---------- Wish list ----------

    @Test
    void wishlistKeepsEachProductOnceAndMovesToTheBasket() {
        shop.addToWishlist(customer, kettle.getId());
        shop.addToWishlist(customer, kettle.getId());
        shop.addToWishlist(customer, bread.getId());
        assertEquals(List.of(kettle, bread), shop.wishlist(customer));

        Basket basket = new Basket();
        shop.moveWishlistToBasket(customer, basket, kettle.getId());
        assertEquals(1, basket.quantityOf(kettle.getId()));
        assertEquals(List.of(bread), shop.wishlist(customer));
        assertThrows(NotFoundException.class, () -> shop.addToWishlist(customer, 999));
    }

    // ---------- Checkout ----------

    @Test
    void checkoutMovesMoneyReducesStockAndKeepsAReceipt() {
        Basket basket = new Basket();
        basket.add(speaker.getId(), 2);                          // 2 x 47.99 = 95.98
        basket.add(bread.getId(), 3);                            // 3 x 1.50 = 4.50
        assertEquals(of("100.48"), shop.basketTotal(basket));

        Receipt receipt = shop.checkout(customer, basket);
        assertEquals(of("100.48"), receipt.total());
        assertEquals(of("16.00"), receipt.vatTotal());           // 2 x 8.00 on the speakers
        assertEquals("R00001", receipt.reference());
        assertEquals(of("99.52"), shop.currentAccountOf(customer).getBalance());
        assertEquals(of("1100.48"), shop.shopAccount().getBalance());
        assertEquals(8, speaker.getStock());
        assertEquals(17, bread.getStock());
        assertTrue(basket.isEmpty());
        assertEquals(1, shop.receiptsFor(customer).size());
        assertEquals(of("100.48"), shop.salesTotal());

        List<bank.model.Transaction> statement = shop.currentAccountOf(customer).transactions();
        assertTrue(statement.get(statement.size() - 1).description().contains("R00001"));
    }

    @Test
    void checkoutIsRefusedWhenTheCustomerCannotPayAndNothingChanges() {
        Basket basket = new Basket();
        basket.add(kettle.getId(), 7);                           // 7 x 36.00 = 252.00 > 200.00
        InsufficientFundsException error = assertThrows(InsufficientFundsException.class,
                () -> shop.checkout(customer, basket));
        assertTrue(error.getMessage().contains("£200.00"));
        assertEquals(of("200.00"), shop.currentAccountOf(customer).getBalance());
        assertEquals(of("1000.00"), shop.shopAccount().getBalance());
        assertEquals(8, kettle.getStock());
        assertFalse(basket.isEmpty());
        assertEquals(0, shop.receipts().size());
    }

    @Test
    void checkoutIsRefusedWhenStockIsShort() {
        Basket basket = new Basket();
        basket.add(speaker.getId(), 11);
        assertThrows(InsufficientStockException.class, () -> shop.checkout(customer, basket));
        assertEquals(10, speaker.getStock());
        assertEquals(of("200.00"), shop.currentAccountOf(customer).getBalance());
    }

    @Test
    void checkoutRefusesFoodPastItsSoldByDateAndEmptyBaskets() {
        Basket basket = new Basket();
        assertThrows(ValidationException.class, () -> shop.checkout(customer, basket));
        basket.add(bread.getId(), 1);
        shop.useClock(clockOn(TODAY.plusDays(4)));               // sold-by was today + 3
        assertThrows(ValidationException.class, () -> shop.checkout(customer, basket));
        assertEquals(20, bread.getStock());
    }

    @Test
    void salesCanDropStockBelowTheMinimumWhichTriggersTheReorderAlert() {
        Basket basket = new Basket();
        basket.add(kettle.getId(), 6);                           // 8 - 6 = 2, minimum is 3
        // 6 x 36.00 = 216.00; top the customer up first
        shop.bank().deposit(shop.currentAccountOf(customer).getAccountNumber(), of("100"));
        shop.checkout(customer, basket);
        assertTrue(kettle.needsReorder());
        assertTrue(shop.lowStock().contains(kettle));
    }

    // ---------- Accounts and sign-in ----------

    @Test
    void registeringACustomerCreatesTheBankRecordAndCurrentAccount() {
        assertEquals("Jo Bloggs", shop.customerOf(customer).fullName());
        assertEquals(bank.model.AccountType.CURRENT, shop.currentAccountOf(customer).type());
        assertEquals(1, shop.customers().size());
    }

    @Test
    void signInChecksTheHashedPassword() {
        assertTrue(shop.authenticate("shopper", "long password".toCharArray()).isPresent());
        assertTrue(shop.authenticate("SHOPPER", "long password".toCharArray()).isPresent());
        assertTrue(shop.authenticate("shopper", "wrong password".toCharArray()).isEmpty());
        assertTrue(shop.authenticate("nobody", "long password".toCharArray()).isEmpty());
    }

    @Test
    void registrationRulesAreEnforced() {
        char[] good = "long password".toCharArray();
        assertThrows(ValidationException.class, () -> shop.registerCustomer("ab", good, "A", "B",
                LocalDate.of(1990, 1, 1), null));
        assertThrows(ValidationException.class, () -> shop.registerCustomer("newuser", "short".toCharArray(), "A",
                "B", LocalDate.of(1990, 1, 1), null));
        assertThrows(ValidationException.class, () -> shop.registerCustomer("shopper", good, "A", "B",
                LocalDate.of(1990, 1, 1), null));
        int customersBefore = shop.bank().customers().size();
        assertThrows(ValidationException.class, () -> shop.registerCustomer("another", good, "A", "B",
                LocalDate.of(2999, 1, 1), null));       // bad date of birth: nothing half-created
        assertEquals(customersBefore, shop.bank().customers().size());
    }

    @Test
    void thereIsOnlyOneOwner() {
        assertFalse(shop.hasOwner());
        shop.createOwner("boss", "owner password".toCharArray());
        assertTrue(shop.hasOwner());
        assertThrows(ValidationException.class, () -> shop.createOwner("boss2", "owner password".toCharArray()));
        assertTrue(shop.authenticate("boss", "owner password".toCharArray()).orElseThrow().isOwner());
    }

    @Test
    void basketRulesAreEnforced() {
        Basket basket = new Basket();
        basket.add(bread.getId(), 2);
        basket.add(bread.getId(), 1);
        assertEquals(3, basket.quantityOf(bread.getId()));
        assertThrows(ValidationException.class, () -> basket.add(bread.getId(), 0));
        basket.setQuantity(bread.getId(), 0);
        assertTrue(basket.isEmpty());
        BigDecimal empty = shop.basketTotal(basket);
        assertEquals(of("0.00"), empty);
        assertEquals(Product.STANDARD_VAT, new BigDecimal("0.20"));
    }

    @Test
    void aSalePriceLowersThePriceAndKeepsTheListPrice() {
        BigDecimal before = speaker.priceIncVat();
        speaker.setDiscountPercent(25);
        assertTrue(speaker.onSale());
        assertEquals(before, speaker.listPriceIncVat());
        assertTrue(speaker.priceIncVat().compareTo(before) < 0);
        assertThrows(ValidationException.class, () -> speaker.setDiscountPercent(95));
        assertThrows(ValidationException.class, () -> speaker.setDiscountPercent(-1));
    }

    @Test
    void topSellersAndSalesTotalsFollowCheckouts() {
        Basket basket = new Basket();
        basket.add(speaker.getId(), 2);
        shop.checkout(customer, basket);
        assertEquals(2, shop.unitsSold());
        assertEquals("Speaker", shop.topSellers(3).get(0).name());
        assertEquals(2, shop.topSellers(3).get(0).units());
        assertTrue(shop.stockValueAtCost().signum() > 0);
        assertTrue(shop.bank().auditLog().stream().anyMatch(e -> e.action().startsWith("Bought")));
    }

    @Test
    void salesExportHasOneRowPerLine() {
        Basket basket = new Basket();
        basket.add(speaker.getId(), 1);
        basket.add(bread.getId(), 3);
        shop.checkout(customer, basket);
        String csv = SalesExporter.toCsv(shop.receipts());
        assertEquals(3, csv.split("\r\n").length);
    }
}
