package shop.ui;

import bank.model.Money;
import shop.model.Product;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.function.BiConsumer;

/** A larger view of one product, with the full price breakdown and buying options. */
final class ProductDetailDialog extends JDialog {

    ProductDetailDialog(Component parent, Product product, LocalDate today, BiConsumer<Product, Integer> onAdd,
                        java.util.function.Consumer<Product> onWish) {
        super(javax.swing.SwingUtilities.getWindowAncestor(parent), product.getName(),
                ModalityType.APPLICATION_MODAL);
        boolean available = product.getStock() > 0 && product.isSellableOn(today);

        JLabel picture = new JLabel(new ImageIcon(ProductImages.image(product, 380, 270)));
        picture.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 8));

        JLabel title = new JLabel(product.getName());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        JLabel category = new JLabel(product.category().toString());
        category.setForeground(Theme.MUTED);

        StringBuilder info = new StringBuilder(product.getDescription()).append("\n").append(product.details());
        info.append("\n\nPrice ").append(Money.format(product.priceIncVat()));
        if (product.onSale()) {
            info.append("  (was ").append(Money.format(product.listPriceIncVat())).append(", ")
                    .append(product.getDiscountPercent()).append("% off)");
        }
        info.append("\nincluding ").append(Money.format(product.vatPerUnit())).append(" VAT (")
                .append(product.vatRate().movePointRight(2).stripTrailingZeros().toPlainString()).append("%)");
        info.append("\n\n").append(available ? product.getStock() + " in stock" : "Currently unavailable");
        JTextArea text = new JTextArea(info.toString(), 9, 26);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setOpaque(false);

        JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, Math.max(1, product.getStock()), 1));
        JButton add = new JButton("Add to basket");
        add.setEnabled(available);
        add.addActionListener(e -> {
            onAdd.accept(product, (Integer) quantity.getValue());
            dispose();
        });
        JButton wish = new JButton("Add to wish list");
        wish.addActionListener(e -> {
            onWish.accept(product);
            dispose();
        });
        JPanel buy = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buy.add(new JLabel("Quantity"));
        buy.add(quantity);
        buy.add(add);
        buy.add(wish);

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setBorder(BorderFactory.createEmptyBorder(16, 8, 14, 16));
        JPanel head = new JPanel(new BorderLayout());
        head.add(title, BorderLayout.NORTH);
        head.add(category, BorderLayout.SOUTH);
        right.add(head, BorderLayout.NORTH);
        right.add(text, BorderLayout.CENTER);
        right.add(buy, BorderLayout.SOUTH);

        add(picture, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(parent);
    }
}
