package shop.ui;

import shop.model.Basket;
import shop.model.Product;
import shop.model.ShopUser;
import shop.service.Shop;
import shop.service.ShopDemo;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders the real screens to PNG files for the documentation.
 *
 * <p>Run after {@code mvn test-compile}: {@code java -cp target/classes:target/test-classes:<dependencies>
 * shop.ui.Screenshots docs/images}.
 */
public final class Screenshots {

    private Screenshots() {
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "docs/images");
        out.mkdirs();
        SwingUtilities.invokeAndWait(Theme::install);
        SwingUtilities.invokeAndWait(() -> {
            try {
                render(out);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        System.exit(0);
    }

    private static void render(File out) throws Exception {
        Shop shop = new Shop();
        ShopDemo.populate(shop);
        ShopUser owner = shop.createOwner("owner", "owner password".toCharArray());
        Product eggs = shop.lowStock().get(0);
        shop.placeOrder(eggs.getId(), 30);

        ShopUser demo = shop.authenticate(ShopDemo.DEMO_USERNAME, ShopDemo.DEMO_PASSWORD.toCharArray())
                .orElseThrow();
        Basket first = new Basket();
        first.add(shop.search("speaker", null).get(0).getId(), 1);
        first.add(shop.search("bread", null).get(0).getId(), 2);
        shop.checkout(demo, first);

        // owner screens
        ShopContext ownerContext = new ShopContext(shop, owner, () -> { });
        OwnerFrame ownerFrame = new OwnerFrame(ownerContext, "~/.supermarket-system");
        shoot(ownerFrame, new String[] {"owner-dashboard", "owner-products", "owner-stock", "owner-suppliers", "owner-sales",
            "owner-account"},
                out, tabs -> { });

        // customer screens
        ShopContext customerContext = new ShopContext(shop, demo, () -> { });
        customerContext.basket().add(shop.search("chocolate", null).get(0).getId(), 2);
        customerContext.basket().add(shop.search("kettle", null).get(0).getId(), 1);
        shop.addToWishlist(demo, shop.search("honey", null).get(0).getId());
        shop.addToWishlist(demo, shop.search("lamp", null).get(0).getId());
        CustomerFrame customerFrame = new CustomerFrame(customerContext, "~/.supermarket-system");
        shoot(customerFrame, new String[] {"store", "wishlist", "basket", "my-account"}, out, tabs -> { });
        customerContext.refresh();
    }

    private interface Prepare {
        void run(JTabbedPane tabs);
    }

    private static void shoot(javax.swing.JFrame frame, String[] names, File out, Prepare prepare)
            throws Exception {
        frame.pack();
        frame.setSize(1100, 660);
        JTabbedPane tabs = find(frame, JTabbedPane.class).get(0);
        prepare.run(tabs);
        for (int i = 0; i < names.length; i++) {
            tabs.setSelectedIndex(i);
            frame.validate();
            save(frame.getRootPane(), new File(out, names[i] + ".png"));
        }
        frame.dispose();
    }

    private static void save(JComponent component, File file) throws Exception {
        component.doLayout();
        BufferedImage image = new BufferedImage(component.getWidth(), component.getHeight(),
                BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        component.paint(g);
        g.dispose();
        ImageIO.write(image, "png", file);
    }

    private static <T extends Component> List<T> find(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container container) {
                found.addAll(find(container, type));
            }
        }
        return found;
    }
}
