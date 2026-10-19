package shop.ui;

import bank.model.Account;
import bank.model.Money;
import bank.model.Transaction;
import shop.model.ShopUser;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** The shop's bank account and statement, plus the customers' accounts (the owner can pay money in). */
final class ShopAccountPanel extends JPanel {

    private final ShopContext context;
    private final JLabel summary = new JLabel();
    private final RowTableModel<Transaction> statementModel;
    private final RowTableModel<ShopUser> customerModel;
    private final JTable customerTable;

    ShopAccountPanel(ShopContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 15f));

        statementModel = new RowTableModel<>(new String[] {"Date", "Type", "Amount", "Balance", "Details"},
                List.<Function<Transaction, Object>>of(
                        Transaction::date,
                        t -> t.type().label(),
                        Transaction::signedAmount,
                        Transaction::balanceAfter,
                        Transaction::description));
        JTable statement = Ui.table(statementModel);
        statement.setAutoCreateRowSorter(false);
        Ui.money(statement, 2, 3);
        statement.getColumnModel().getColumn(4).setPreferredWidth(320);

        customerModel = new RowTableModel<>(new String[] {"Username", "Name", "Account", "Balance"},
                List.<Function<ShopUser, Object>>of(
                        ShopUser::getUsername,
                        u -> context.shop().customerOf(u).fullName(),
                        u -> context.shop().currentAccountOf(u).getAccountNumber(),
                        u -> context.shop().currentAccountOf(u).getBalance()));
        customerTable = Ui.table(customerModel);
        Ui.money(customerTable, 3);

        JButton deposit = new JButton("Pay money into the selected customer's account");
        deposit.addActionListener(e -> {
            int row = customerTable.getSelectedRow();
            if (row < 0) {
                Ui.info(this, "Select a customer first.");
                return;
            }
            ShopUser customer = customerModel.rowAt(customerTable.convertRowIndexToModel(row));
            String text = JOptionPane.showInputDialog(this, "Amount in pounds:", "Pay in", JOptionPane.PLAIN_MESSAGE);
            if (text != null) {
                context.attempt(this, "Paid money into " + customer.getUsername() + "'s account", () -> context.shop().bank().deposit(
                        context.shop().currentAccountOf(customer).getAccountNumber(), Money.parse(text)));
            }
        });

        JPanel upper = new JPanel(new BorderLayout(4, 4));
        upper.add(summary, BorderLayout.NORTH);
        upper.add(Ui.scroll(statement, 1000, 200), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(deposit);
        JPanel lower = new JPanel(new BorderLayout(4, 4));
        lower.add(new JLabel("Customer accounts"), BorderLayout.NORTH);
        lower.add(Ui.scroll(customerTable, 1000, 140), BorderLayout.CENTER);
        lower.add(buttons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, upper, lower);
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);

        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        Account account = context.shop().shopAccount();
        summary.setText("Shop account " + account.getAccountNumber() + ":  " + Money.format(account.getBalance())
                + "     Sales to date: " + Money.format(context.shop().salesTotal()));
        List<Transaction> newestFirst = new ArrayList<>(account.transactions());
        Collections.reverse(newestFirst);
        statementModel.setRows(newestFirst);
        customerModel.setRows(context.shop().customers());
    }
}
