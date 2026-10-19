package shop.ui;

import shop.model.Category;
import shop.model.InsufficientStockException;
import shop.model.Product;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The customer's shop window: a grid of product cards with filters, sorting and a detail view. */
final class StorePanel extends JPanel {

    /** A panel that follows the width of the scroll pane, so the cards wrap instead of scrolling sideways. */
    private static final class Shelf extends JPanel implements Scrollable {
        Shelf() {
            super(new WrapLayout(FlowLayout.LEFT, 14, 14));
            setBackground(Theme.BACKGROUND);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(ProductCard.WIDTH * 3, ProductCard.HEIGHT * 2);
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return ProductCard.HEIGHT;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final String[] SORTS = {"Name", "Price: low to high", "Price: high to low", "Biggest discount"};

    private final ShopContext context;
    private final JTextField search = new JTextField(16);
    private final JComboBox<Object> categoryFilter = new JComboBox<>();
    private final JComboBox<String> sort = new JComboBox<>(SORTS);
    private final JCheckBox inStockOnly = new JCheckBox("In stock only");
    private final JCheckBox onSaleOnly = new JCheckBox("On sale");
    private final JLabel count = new JLabel();
    private final Shelf shelf = new Shelf();

    StorePanel(ShopContext context) {
        super(new BorderLayout(0, 10));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        categoryFilter.addItem("All categories");
        for (Category category : Category.values()) {
            categoryFilter.addItem(category);
        }

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(new JLabel("Search"));
        top.add(search);
        top.add(categoryFilter);
        top.add(new JLabel("Sort by"));
        top.add(sort);
        top.add(inStockOnly);
        top.add(onSaleOnly);
        count.setForeground(Theme.MUTED);
        top.add(count);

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
        sort.addActionListener(e -> reload());
        inStockOnly.addActionListener(e -> reload());
        onSaleOnly.addActionListener(e -> reload());

        JScrollPane scroll = new JScrollPane(shelf);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        Object filter = categoryFilter.getSelectedItem();
        Category category = filter instanceof Category c ? c : null;
        LocalDate today = context.shop().today();

        List<Product> shown = new ArrayList<>();
        for (Product product : context.shop().search(search.getText(), category)) {
            boolean available = product.getStock() > 0 && product.isSellableOn(today);
            if ((!inStockOnly.isSelected() || available) && (!onSaleOnly.isSelected() || product.onSale())) {
                shown.add(product);
            }
        }
        Comparator<Product> order = switch (sort.getSelectedIndex()) {
            case 1 -> Comparator.comparing(Product::priceIncVat);
            case 2 -> Comparator.comparing(Product::priceIncVat).reversed();
            case 3 -> Comparator.comparingInt(Product::getDiscountPercent).reversed();
            default -> Comparator.comparing(p -> p.getName().toLowerCase(java.util.Locale.ROOT));
        };
        shown.sort(order);

        shelf.removeAll();
        for (Product product : shown) {
            shelf.add(new ProductCard(product, today, this::open, p -> addToBasket(p, 1), this::wish));
        }
        if (shown.isEmpty()) {
            shelf.add(new JLabel("No products match your search.", SwingConstants.LEFT));
        }
        count.setText(shown.size() + " product" + (shown.size() == 1 ? "" : "s"));
        shelf.revalidate();
        shelf.repaint();
    }

    private void open(Product product) {
        new ProductDetailDialog(this, product, context.shop().today(), this::addToBasket, this::wish)
                .setVisible(true);
    }

    private void wish(Product product) {
        context.attempt(this, () -> context.shop().addToWishlist(context.user(), product.getId()));
    }

    private void addToBasket(Product product, int wanted) {
        context.attempt(this, () -> {
            if (!product.isSellableOn(context.shop().today())) {
                throw new bank.model.ValidationException(product.getName() + " is out of date and cannot be sold.");
            }
            if (context.basket().quantityOf(product.getId()) + wanted > product.getStock()) {
                throw new InsufficientStockException("Only " + product.getStock() + " of " + product.getName()
                        + " in stock.");
            }
            context.basket().add(product.getId(), wanted);
        });
    }
}
