package shop;

import bank.store.JsonStore;
import shop.model.ShopUser;
import shop.service.Shop;
import shop.ui.AuthDialogs;
import shop.ui.CustomerFrame;
import shop.ui.OwnerFrame;
import shop.ui.ProductImages;
import shop.ui.ShopContext;
import shop.ui.Theme;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Starts the supermarket.
 *
 * <p>Usage: {@code java -jar supermarket-banking-system.jar [--data FOLDER]}. Data is kept in
 * {@code ~/.supermarket-system} unless a folder is given.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Path dataDir = Path.of(System.getProperty("user.home"), ".supermarket-system");
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals("--data")) {
                dataDir = Path.of(args[i + 1]);
            }
        }
        final Path folder = dataDir;
        SwingUtilities.invokeLater(() -> start(folder));
    }

    private static void start(Path folder) {
        Theme.install();
        ProductImages.setImageFolder(folder.resolve("images"));

        JsonStore<Shop> store = new JsonStore<>(folder.resolve("shop.json"), Shop.class);
        Shop shop = store.load().orElseGet(Shop::new);
        Runnable saver = () -> store.save(shop);

        if (!shop.hasOwner()) {
            if (!AuthDialogs.createOwner(null, shop)) {
                return;
            }
            saver.run();
        }
        Optional<ShopUser> user = AuthDialogs.signIn(null, shop, saver);
        if (user.isEmpty()) {
            return;
        }

        ShopContext context = new ShopContext(shop, user.get(), saver);
        if (user.get().isOwner()) {
            new OwnerFrame(context, folder.toString()).setVisible(true);
        } else {
            new CustomerFrame(context, folder.toString()).setVisible(true);
        }
    }
}
