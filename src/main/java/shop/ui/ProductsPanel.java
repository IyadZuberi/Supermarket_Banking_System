package shop.ui;

import shop.model.Category;
import shop.model.Product;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Function;

/** The owner's product list: add, edit and remove products and see their stock at a glance. */
final class ProductsPanel extends JPanel {

    private final ShopContext context;
    private final JTextField search = new JTextField(18);
    private final JComboBox<Object> categoryFilter = new JComboBox<>();
    private final RowTableModel<Product> model;
    private final JTable table;

    ProductsPanel(ShopContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        categoryFilter.addItem("All categories");
        for (Category category : Category.values()) {
            categoryFilter.addItem(category);
        }

        model = new RowTableModel<>(
                new String[] {"", "ID", "Name", "Category", "Supplier", "Price (incl. VAT)", "Sale", "Stock", "Min",
                    "Max", "Details"},
                List.<Function<Product, Object>>of(
                        p -> ProductImages.icon(p, 56, 40),
                        Product::getId,
                        Product::getName,
                        Product::category,
                        p -> context.shop().supplier(p.getSupplierId()).getName(),
                        Product::priceIncVat,
                        p -> p.onSale() ? "-" + p.getDiscountPercent() + "%" : "",
                        Product::getStock,
                        Product::getMinStock,
                        Product::getMaxStock,
                        Product::details));
        table = Ui.table(model, 1, 6, 8, 9);
        Ui.money(table, 5);
        table.setRowHeight(46);
        table.getColumnModel().getColumn(0).setPreferredWidth(64);
        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.getColumnModel().getColumn(7).setCellRenderer(new LowStockRenderer());
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        table.getColumnModel().getColumn(10).setPreferredWidth(260);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Search:"));
        top.add(search);
        top.add(categoryFilter);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                reload();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                reload();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                reload();
            }
        });
        categoryFilter.addActionListener(e -> reload());

        JButton add = new JButton("Add product");
        JButton edit = new JButton("Edit");
        JButton remove = new JButton("Remove");
        add.addActionListener(e -> {
            if (context.shop().suppliers().isEmpty()) {
                Ui.info(this, "Add a supplier first (Suppliers tab).");
            } else {
                new ProductDialog(this, context, null).setVisible(true);
            }
        });
        edit.addActionListener(e -> selected(p -> new ProductDialog(this, context, p).setVisible(true)));
        remove.addActionListener(e -> selected(p -> {
            if (ShopContext.confirm(this, "Remove " + p.getName() + " from the shop?")) {
                context.attempt(this, "Removed product " + p.getName(), () -> context.shop().removeProduct(p.getId()));
            }
        }));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(edit);
        buttons.add(remove);

        add(top, BorderLayout.NORTH);
        add(Ui.scroll(table, 1000, 380), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        Object filter = categoryFilter.getSelectedItem();
        Category category = filter instanceof Category c ? c : null;
        model.setRows(context.shop().search(search.getText(), category));
    }

    private void selected(java.util.function.Consumer<Product> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Select a product first.");
            return;
        }
        action.accept(model.rowAt(table.convertRowIndexToModel(row)));
    }

    /** Shows the stock figure in red when the product is below its minimum level. */
    private final class LowStockRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, column);
            label.setHorizontalAlignment(SwingConstants.RIGHT);
            Product product = model.rowAt(t.convertRowIndexToModel(row));
            label.setForeground(selected ? t.getSelectionForeground()
                    : product.needsReorder() ? new Color(0xB00020) : t.getForeground());
            return label;
        }
    }
}
