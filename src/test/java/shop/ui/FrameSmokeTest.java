package shop.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import shop.model.ShopUser;
import shop.service.Shop;
import shop.service.ShopDemo;

import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Builds both real windows against demo data and drives a purchase. Skipped on machines with no display. */
@DisabledIf("isHeadless")
class FrameSmokeTest {

    static boolean isHeadless() {
        return java.awt.GraphicsEnvironment.isHeadless();
    }

    @Test
    void ownerAndCustomerWindowsBuildAndAPurchaseRefreshesThem() throws Exception {
        Shop shop = new Shop();
        ShopDemo.populate(shop);
        ShopUser owner = shop.createOwner("owner", "owner password".toCharArray());
        ShopUser customer = shop.authenticate(ShopDemo.DEMO_USERNAME, ShopDemo.DEMO_PASSWORD.toCharArray())
                .orElseThrow();
        AtomicInteger saves = new AtomicInteger();

        SwingUtilities.invokeAndWait(() -> {
            ShopContext ownerContext = new ShopContext(shop, owner, saves::incrementAndGet);
            OwnerFrame ownerFrame = new OwnerFrame(ownerContext, "memory");
            ownerFrame.pack();
            assertEquals(6, firstTabs(ownerFrame).getTabCount());
            ownerFrame.dispose();

            ShopContext customerContext = new ShopContext(shop, customer, saves::incrementAndGet);
            CustomerFrame customerFrame = new CustomerFrame(customerContext, "memory");
            customerFrame.pack();
            assertEquals(4, firstTabs(customerFrame).getTabCount());

            int stockBefore = shop.products().get(0).getStock();
            customerContext.attempt(customerFrame, () -> customerContext.basket().add(shop.products().get(0).getId(), 2));
            customerContext.attempt(customerFrame, () -> shop.checkout(customer, customerContext.basket()));
            assertEquals(stockBefore - 2, shop.products().get(0).getStock());
            assertTrue(saves.get() >= 2, "each successful action is saved");
            customerFrame.dispose();
        });
    }

    private static JTabbedPane firstTabs(Container root) {
        for (Component child : root.getComponents()) {
            if (child instanceof JTabbedPane tabs) {
                return tabs;
            }
            if (child instanceof Container container) {
                JTabbedPane found = firstTabs(container);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
