package shop.ui;

import shop.model.Product;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Function;

/** Products the customer has saved for later. The list is kept between visits. */
final class WishlistPanel extends JPanel {

    private final ShopContext context;
    private final RowTableModel<Product> model;
    private final JTable table;

    WishlistPanel(ShopContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        model = new RowTableModel<>(new String[] {"", "Product", "Category", "Price", "In stock"},
                List.<Function<Product, Object>>of(
                        p -> ProductImages.icon(p, 56, 40),
                        Product::getName,
                        Product::category,
                        Product::priceIncVat,
                        p -> p.getStock() > 0 ? String.valueOf(p.getStock()) : "Out of stock"));
        table = Ui.table(model, 4);
        Ui.money(table, 3);
        table.setRowHeight(46);
        table.getColumnModel().getColumn(0).setMaxWidth(70);

        JButton move = new JButton("Move to basket");
        JButton remove = new JButton("Remove from wish list");
        move.addActionListener(e -> selected(p -> context.attempt(this, () ->
                context.shop().moveWishlistToBasket(context.user(), context.basket(), p.getId()))));
        remove.addActionListener(e -> selected(p -> context.attempt(this, () ->
                context.user().removeFromWishlist(p.getId()))));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(move);
        buttons.add(remove);

        add(new JLabel("Your wish list"), BorderLayout.NORTH);
        add(Ui.scroll(table, 700, 360), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        model.setRows(context.shop().wishlist(context.user()));
    }

    private void selected(java.util.function.Consumer<Product> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Select a product first.");
            return;
        }
        action.accept(model.rowAt(table.convertRowIndexToModel(row)));
    }
}
