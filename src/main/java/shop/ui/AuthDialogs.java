package shop.ui;

import bank.model.Address;
import bank.model.BankException;
import shop.model.ShopUser;
import shop.service.Shop;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Optional;

/** First-run owner set-up, sign-in and customer registration. */
public final class AuthDialogs {

    private AuthDialogs() {
    }

    /** First run: there is no owner yet, so create one. Returns true when done. */
    public static boolean createOwner(Component parent, Shop shop) {
        JTextField username = new JTextField("owner", 16);
        JPasswordField password = new JPasswordField(16);
        JPasswordField confirm = new JPasswordField(16);
        while (true) {
            var form = Ui.form(new String[] {"Owner username", "Password (8+ characters)", "Repeat password"},
                    new JComponent[] {username, password, confirm});
            int choice = JOptionPane.showConfirmDialog(parent, form, "Create the owner account",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return false;
            }
            char[] first = password.getPassword();
            char[] second = confirm.getPassword();
            try {
                if (!Arrays.equals(first, second)) {
                    Ui.error(parent, "The two passwords do not match.");
                    continue;
                }
                shop.createOwner(username.getText(), first);
                return true;
            } catch (BankException e) {
                Ui.error(parent, e.getMessage());
            } finally {
                Arrays.fill(first, '\0');
                Arrays.fill(second, '\0');
            }
        }
    }

    /** Sign in, or register as a new customer. Returns empty if the user cancels. */
    public static Optional<ShopUser> signIn(Component parent, Shop shop, Runnable saver) {
        JTextField username = new JTextField(16);
        JPasswordField password = new JPasswordField(16);
        String[] options = {"Sign in", "Register as a customer", "Cancel"};
        while (true) {
            var form = Ui.form(new String[] {"Username", "Password"}, new JComponent[] {username, password});
            int choice = JOptionPane.showOptionDialog(parent, form, shop.getName(), JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
            if (choice == 1) {
                Optional<ShopUser> registered = register(parent, shop, saver);
                if (registered.isPresent()) {
                    return registered;
                }
                continue;
            }
            if (choice != 0) {
                return Optional.empty();
            }
            char[] typed = password.getPassword();
            Optional<ShopUser> user = shop.authenticate(username.getText(), typed);
            Arrays.fill(typed, '\0');
            password.setText("");
            if (user.isPresent()) {
                return user;
            }
            Ui.error(parent, "The username or password is wrong.");
        }
    }

    private static Optional<ShopUser> register(Component parent, Shop shop, Runnable saver) {
        JTextField username = new JTextField(16);
        JPasswordField password = new JPasswordField(16);
        JTextField first = new JTextField(16);
        JTextField surname = new JTextField(16);
        JTextField dob = new JTextField("1990-01-01", 16);
        JTextField line1 = new JTextField(16);
        JTextField town = new JTextField(16);
        JTextField postCode = new JTextField(16);
        var form = Ui.form(new String[] {"Username", "Password (8+ characters)", "First name", "Surname",
                        "Date of birth (YYYY-MM-DD)", "Address line", "Town", "Post code"},
                new JComponent[] {username, password, first, surname, dob, line1, town, postCode});
        while (true) {
            int choice = JOptionPane.showConfirmDialog(parent, form, "Register as a customer",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return Optional.empty();
            }
            char[] typed = password.getPassword();
            try {
                ShopUser user = shop.registerCustomer(username.getText(), typed, first.getText(), surname.getText(),
                        LocalDate.parse(dob.getText().trim()),
                        new Address(line1.getText().trim(), "", town.getText().trim(), postCode.getText().trim(),
                                "UK"));
                saver.run();
                Ui.info(parent, "Welcome, " + first.getText().trim() + ". Your current account has been opened.\n"
                        + "Ask the shop to pay money into it before you buy.");
                return Optional.of(user);
            } catch (BankException e) {
                Ui.error(parent, e.getMessage());
            } catch (DateTimeParseException e) {
                Ui.error(parent, "Please enter the date as YYYY-MM-DD, for example 1990-04-25.");
            } finally {
                Arrays.fill(typed, '\0');
            }
        }
    }
}
