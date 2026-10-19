package shop.ui;

import bank.model.Account;
import bank.model.Money;
import bank.model.Transaction;
import shop.model.Receipt;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** The customer's bank account statement and their past receipts. */
final class MyAccountPanel extends JPanel {

    private final ShopContext context;
    private final JLabel summary = new JLabel();
    private final RowTableModel<Transaction> statementModel;
    private final RowTableModel<Receipt> receiptModel;
    private final JTable receiptTable;

    MyAccountPanel(ShopContext context) {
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
        statement.getColumnModel().getColumn(4).setPreferredWidth(260);

        receiptModel = new RowTableModel<>(new String[] {"Receipt", "Date", "Items", "Total"},
                List.<Function<Receipt, Object>>of(
                        Receipt::reference,
                        Receipt::getDate,
                        r -> r.lines().stream().mapToInt(Receipt.Line::quantity).sum(),
                        Receipt::total));
        receiptTable = Ui.table(receiptModel, 2);
        Ui.money(receiptTable, 3);

        JButton view = new JButton("View receipt");
        view.addActionListener(e -> {
            int row = receiptTable.getSelectedRow();
            if (row < 0) {
                Ui.info(this, "Select a receipt first.");
                return;
            }
            show(receiptModel.rowAt(receiptTable.convertRowIndexToModel(row)));
        });

        JPanel upper = new JPanel(new BorderLayout(4, 4));
        upper.add(summary, BorderLayout.NORTH);
        upper.add(Ui.scroll(statement, 800, 200), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(view);
        JPanel lower = new JPanel(new BorderLayout(4, 4));
        lower.add(new JLabel("Your receipts"), BorderLayout.NORTH);
        lower.add(Ui.scroll(receiptTable, 800, 140), BorderLayout.CENTER);
        lower.add(buttons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, upper, lower);
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);
        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        Account account = context.shop().currentAccountOf(context.user());
        summary.setText("Current account " + account.getAccountNumber() + " (sort code " + account.getSortCode()
                + "):  " + Money.format(account.getBalance()));
        List<Transaction> newestFirst = new ArrayList<>(account.transactions());
        Collections.reverse(newestFirst);
        statementModel.setRows(newestFirst);
        List<Receipt> receipts = new ArrayList<>(context.shop().receiptsFor(context.user()));
        Collections.reverse(receipts);
        receiptModel.setRows(receipts);
    }

    private void show(Receipt receipt) {
        JTextArea text = new JTextArea(ReceiptText.format(context.shop().getName(), receipt), 16, 56);
        text.setEditable(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JDialog dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), receipt.reference(),
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.add(new JScrollPane(text));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
