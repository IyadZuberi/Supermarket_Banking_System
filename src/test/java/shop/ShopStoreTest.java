package shop;

import bank.store.JsonStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import shop.model.Basket;
import shop.model.ElectricalProduct;
import shop.model.FoodProduct;
import shop.model.KitchenProduct;
import shop.model.Product;
import shop.model.ShopUser;
import shop.service.Shop;
import shop.service.ShopDemo;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopStoreTest {

    @TempDir
    Path folder;

    @Test
    void wholeShopSurvivesASaveAndLoad() {
        Shop original = new Shop();
        ShopDemo.populate(original);
        ShopUser demo = original.authenticate(ShopDemo.DEMO_USERNAME, ShopDemo.DEMO_PASSWORD.toCharArray())
                .orElseThrow();
        original.addToWishlist(demo, original.products().get(0).getId());
        original.placeOrder(original.lowStock().get(0).getId(), 5);
        Basket basket = new Basket();
        basket.add(original.products().get(7).getId(), 2);
        original.checkout(demo, basket);

        JsonStore<Shop> store = new JsonStore<>(folder.resolve("shop.json"), Shop.class);
        store.save(original);
        Shop loaded = store.load().orElseThrow();

        assertEquals(original.products().size(), loaded.products().size());
        assertEquals(original.suppliers().size(), loaded.suppliers().size());
        assertEquals(original.orders().size(), loaded.orders().size());
        assertEquals(original.receipts().size(), loaded.receipts().size());
        assertEquals(original.shopAccount().getBalance(), loaded.shopAccount().getBalance());
        assertEquals(original.salesTotal(), loaded.salesTotal());
        assertEquals(original.bank().totalHoldings(), loaded.bank().totalHoldings());

        for (int i = 0; i < original.products().size(); i++) {
            Product before = original.products().get(i);
            Product after = loaded.products().get(i);
            assertEquals(before.getClass(), after.getClass());
            assertEquals(before.getName(), after.getName());
            assertEquals(before.getStock(), after.getStock());
            assertEquals(before.priceIncVat(), after.priceIncVat());
            assertEquals(before.details(), after.details());
        }
        assertInstanceOf(FoodProduct.class, loaded.products().get(0));
        assertInstanceOf(ElectricalProduct.class, loaded.products().get(6));
        assertInstanceOf(KitchenProduct.class, loaded.products().get(10));
    }

    @Test
    void loginsWishlistsAndIdCountersSurvive() {
        Shop original = new Shop();
        ShopDemo.populate(original);
        ShopUser demo = original.authenticate(ShopDemo.DEMO_USERNAME, ShopDemo.DEMO_PASSWORD.toCharArray())
                .orElseThrow();
        original.addToWishlist(demo, 3);
        original.createOwner("boss", "owner password".toCharArray());

        JsonStore<Shop> store = new JsonStore<>(folder.resolve("shop.json"), Shop.class);
        store.save(original);
        Shop loaded = store.load().orElseThrow();

        ShopUser again = loaded.authenticate(ShopDemo.DEMO_USERNAME, ShopDemo.DEMO_PASSWORD.toCharArray())
                .orElseThrow();
        assertEquals(1, again.wishlist().size());
        assertTrue(loaded.authenticate("boss", "owner password".toCharArray()).orElseThrow().isOwner());
        assertTrue(loaded.hasOwner());

        // new items continue the numbering instead of reusing ids
        int lastId = loaded.products().get(loaded.products().size() - 1).getId();
        Product extra = loaded.addProduct(new ElectricalProduct("Extra", "", 1, bank.model.Money.of("1"),
                bank.model.Money.of("2"), 1, 1, 5, 12));
        assertEquals(lastId + 1, extra.getId());
    }

    @Test
    void demoDataLooksRight() {
        Shop shop = new Shop();
        ShopDemo.populate(shop);
        assertEquals(13, shop.products().size());
        assertEquals(3, shop.suppliers().size());
        assertEquals(1, shop.lowStock().size());                 // the eggs
        assertEquals("Free-range Eggs", shop.lowStock().get(0).getName());
        assertEquals(bank.model.Money.of("5000"), shop.shopAccount().getBalance());
    }
}
