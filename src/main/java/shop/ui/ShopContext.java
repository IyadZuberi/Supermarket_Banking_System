package shop.ui;

import bank.model.BankException;
import shop.model.Basket;
import shop.model.ShopUser;
import shop.service.Shop;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** What every screen needs: the shop, who is signed in, their basket, and save-and-refresh after a change. */
public final class ShopContext {

    private final Shop shop;
    private final ShopUser user;
    private final Basket basket = new Basket();
    private final Runnable saver;
    private final List<Runnable> listeners = new ArrayList<>();

    public ShopContext(Shop shop, ShopUser user, Runnable saver) {
        this.shop = shop;
        this.user = user;
        this.saver = saver;
    }

    public Shop shop() {
        return shop;
    }

    public ShopUser user() {
        return user;
    }

    public Basket basket() {
        return basket;
    }

    public void onChange(Runnable listener) {
        listeners.add(listener);
    }

    /** Saves to disk and refreshes every screen. */
    public void changed() {
        saver.run();
        refresh();
    }

    public void refresh() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    /**
     * Runs a user action, turning business-rule and input errors into a friendly message instead of a crash.
     * Returns true if the action completed.
     */
    public boolean attempt(Component parent, Runnable action) {
        return attempt(parent, null, action);
    }

    /** As above, and on success records the given text in the audit trail under the signed-in user. */
    public boolean attempt(Component parent, String auditText, Runnable action) {
        try {
            action.run();
            if (auditText != null) {
                shop.bank().audit(user.getUsername(), auditText);
            }
            changed();
            return true;
        } catch (BankException e) {
            Ui.error(parent, e.getMessage());
        } catch (NumberFormatException e) {
            Ui.error(parent, "Please enter a valid number, for example 25.50.");
        } catch (DateTimeParseException e) {
            Ui.error(parent, "Please enter the date as YYYY-MM-DD, for example 2026-03-25.");
        } catch (RuntimeException e) {
            Ui.error(parent, "Something went wrong: " + e.getMessage());
        }
        return false;
    }

    public static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
