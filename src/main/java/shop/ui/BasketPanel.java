package shop.ui;

import bank.model.Money;
import shop.model.Product;
import shop.model.Receipt;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** The basket: change quantities, see the total and the balance that will pay for it, and check out. */
final class BasketPanel extends JPanel {

    private record Line(Product product, int quantity) {
        BigDecimal total() {
            return Money.round(product.priceIncVat().multiply(BigDecimal.valueOf(quantity)));
        }
    }

    private final ShopContext context;
    private final RowTableModel<Line> model;
    private final JTable table;
    private final JLabel summary = new JLabel();
    private final JButton checkout = new JButton("Pay and check out");

    BasketPanel(ShopContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 15f));

        model = new RowTableModel<>(new String[] {"", "Product", "Quantity", "Price each", "Total"},
                List.<Function<Line, Object>>of(
                        l -> ProductImages.icon(l.product(), 56, 40),
                        l -> l.product().getName(),
                        Line::quantity,
                        l -> l.product().priceIncVat(),
                        Line::total));
        table = Ui.table(model, 2);
        Ui.money(table, 3, 4);
        table.setRowHeight(46);
        table.getColumnModel().getColumn(0).setMaxWidth(70);

        JButton plus = new JButton("+1");
        JButton minus = new JButton("-1");
        JButton remove = new JButton("Remove");
        plus.addActionListener(e -> selected(l -> change(l, 1)));
        minus.addActionListener(e -> selected(l -> change(l, -1)));
        remove.addActionListener(e -> selected(l -> {
            context.basket().remove(l.product().getId());
            context.refresh();
        }));
        checkout.addActionListener(e -> pay());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(plus);
        buttons.add(minus);
        buttons.add(remove);
        buttons.add(checkout);

        add(summary, BorderLayout.NORTH);
        add(Ui.scroll(table, 700, 340), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        List<Line> lines = new ArrayList<>();
        for (var entry : context.basket().lines().entrySet()) {
            lines.add(new Line(context.shop().product(entry.getKey()), entry.getValue()));
        }
        model.setRows(lines);
        BigDecimal total = context.shop().basketTotal(context.basket());
        BigDecimal balance = context.shop().currentAccountOf(context.user()).getBalance();
        summary.setText("Basket total " + Money.format(total) + "     Your current account: "
                + Money.format(balance));
        checkout.setEnabled(!lines.isEmpty());
    }

    private void selected(java.util.function.Consumer<Line> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Select a line first.");
            return;
        }
        action.accept(model.rowAt(table.convertRowIndexToModel(row)));
    }

    private void change(Line line, int delta) {
        int wanted = line.quantity() + delta;
        if (wanted > line.product().getStock()) {
            Ui.error(this, "Only " + line.product().getStock() + " of " + line.product().getName() + " in stock.");
            return;
        }
        context.basket().setQuantity(line.product().getId(), wanted);
        context.refresh();
    }

    private void pay() {
        Receipt[] receipt = new Receipt[1];
        if (context.attempt(this, () -> receipt[0] = context.shop().checkout(context.user(), context.basket()))) {
            show(receipt[0]);
        }
    }

    private void show(Receipt receipt) {
        JTextArea text = new JTextArea(ReceiptText.format(context.shop().getName(), receipt), 16, 56);
        text.setEditable(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JDialog dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), "Payment complete",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.add(new JScrollPane(text));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
