package shop.ui;

import bank.model.Money;
import shop.model.Order;
import shop.model.Product;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** Low-stock alerts, ordering from suppliers, and receiving deliveries. */
final class StockPanel extends JPanel {

    private final ShopContext context;
    private final JLabel heading = new JLabel();
    private final RowTableModel<Product> lowModel;
    private final JTable lowTable;
    private final RowTableModel<Order> orderModel;

    StockPanel(ShopContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lowModel = new RowTableModel<>(
                new String[] {"Product", "In stock", "Minimum", "Maximum", "On order", "Suggested order",
                    "Unit cost", "Supplier"},
                List.<Function<Product, Object>>of(
                        Product::getName,
                        Product::getStock,
                        Product::getMinStock,
                        Product::getMaxStock,
                        p -> context.shop().onOrder(p.getId()),
                        p -> Math.max(0, p.recommendedOrder() - context.shop().onOrder(p.getId())),
                        Product::getCostPrice,
                        p -> context.shop().supplier(p.getSupplierId()).getName()));
        lowTable = Ui.table(lowModel, 1, 2, 3, 4, 5);
        Ui.money(lowTable, 6);

        orderModel = new RowTableModel<>(
                new String[] {"Order", "Product", "Supplier", "Quantity", "Total paid", "Placed", "Expected",
                    "Status"},
                List.<Function<Order, Object>>of(
                        Order::getId,
                        Order::getProductName,
                        Order::getSupplierName,
                        Order::getQuantity,
                        Order::total,
                        Order::getPlacedOn,
                        Order::getExpectedOn,
                        o -> o.isDelivered() ? "Delivered" : "On its way"));
        JTable orderTable = Ui.table(orderModel, 0, 3);
        Ui.money(orderTable, 4);

        JButton orderSuggested = new JButton("Order suggested amount");
        JButton orderCustom = new JButton("Order a different amount");
        JButton receive = new JButton("Receive due deliveries");
        orderSuggested.addActionListener(e -> selectedLow(p -> {
            int quantity = Math.max(0, p.recommendedOrder() - context.shop().onOrder(p.getId()));
            order(p, quantity);
        }));
        orderCustom.addActionListener(e -> selectedLow(p -> {
            String text = JOptionPane.showInputDialog(this, "How many " + p.getName() + " to order?",
                    "Order stock", JOptionPane.PLAIN_MESSAGE);
            if (text != null) {
                try {
                    order(p, Integer.parseInt(text.trim()));
                } catch (NumberFormatException ex) {
                    Ui.error(this, "Please enter a whole number.");
                }
            }
        }));
        receive.addActionListener(e -> {
            int[] count = new int[1];
            if (context.attempt(this, "Received due deliveries", () -> count[0] = context.shop().receiveDueOrders().size())) {
                Ui.info(this, count[0] == 0 ? "No deliveries are due yet." : count[0] + " delivery(ies) received.");
            }
        });

        JPanel upperButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        upperButtons.add(orderSuggested);
        upperButtons.add(orderCustom);
        JPanel upper = new JPanel(new BorderLayout(4, 4));
        upper.add(heading, BorderLayout.NORTH);
        upper.add(Ui.scroll(lowTable, 1000, 160), BorderLayout.CENTER);
        upper.add(upperButtons, BorderLayout.SOUTH);

        JPanel lowerButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        lowerButtons.add(receive);
        JPanel lower = new JPanel(new BorderLayout(4, 4));
        lower.add(new JLabel("Orders placed with suppliers (newest first)"), BorderLayout.NORTH);
        lower.add(Ui.scroll(orderTable, 1000, 160), BorderLayout.CENTER);
        lower.add(lowerButtons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, upper, lower);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);

        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        List<Product> low = context.shop().lowStock();
        heading.setText(low.isEmpty() ? "All products are above their minimum stock level."
                : low.size() + " product(s) below the minimum stock level. Shop account: "
                + Money.format(context.shop().shopAccount().getBalance()));
        lowModel.setRows(low);
        List<Order> newestFirst = new ArrayList<>(context.shop().orders());
        Collections.reverse(newestFirst);
        orderModel.setRows(newestFirst);
    }

    private void selectedLow(java.util.function.Consumer<Product> action) {
        int row = lowTable.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Select a product in the low-stock list first.");
            return;
        }
        action.accept(lowModel.rowAt(lowTable.convertRowIndexToModel(row)));
    }

    private void order(Product product, int quantity) {
        context.attempt(this, "Ordered " + quantity + " x " + product.getName(), () -> {
            Order order = context.shop().placeOrder(product.getId(), quantity);
            Ui.info(this, "Ordered " + order.getQuantity() + " x " + order.getProductName() + " from "
                    + order.getSupplierName() + ".\nPaid " + Money.format(order.total())
                    + " (including " + Money.format(Order.DELIVERY_CHARGE) + " delivery).\nExpected "
                    + order.getExpectedOn() + ".");
        });
    }
}
