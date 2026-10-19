package shop.ui;

import bank.model.Money;
import shop.model.Product;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.function.Consumer;

/** One product in the catalogue: picture, name, price, stock and quick actions. */
final class ProductCard extends JPanel {

    static final int WIDTH = 232;
    static final int HEIGHT = 322;
    private static final int PICTURE_W = 208;
    private static final int PICTURE_H = 148;

    ProductCard(Product product, LocalDate today, Consumer<Product> onOpen, Consumer<Product> onAdd,
                Consumer<Product> onWish) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        boolean available = product.getStock() > 0 && product.isSellableOn(today);

        JLabel picture = new JLabel(new ImageIcon(withBadge(product, available)));
        picture.setAlignmentX(Component.LEFT_ALIGNMENT);
        picture.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        picture.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onOpen.accept(product);
            }
        });

        JLabel name = new JLabel("<html><b>" + product.getName().replace("&", "&amp;").replace("<", "&lt;") + "</b></html>");
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel category = new JLabel(product.category().toString());
        category.setForeground(Theme.MUTED);
        category.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel price = new JLabel(priceHtml(product));
        price.setAlignmentX(Component.LEFT_ALIGNMENT);

        String stockText = !product.isSellableOn(today) ? "Out of date"
                : product.getStock() == 0 ? "Out of stock"
                : product.getStock() <= product.getMinStock() ? "Only " + product.getStock() + " left"
                : "In stock";
        JLabel stock = new JLabel(stockText);
        stock.setForeground(available ? (product.getStock() <= product.getMinStock() ? new Color(0xB9770E)
                : Theme.POSITIVE) : Theme.NEGATIVE);
        stock.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton add = new JButton("Add to basket");
        add.setEnabled(available);
        add.addActionListener(e -> onAdd.accept(product));
        JButton wish = new JButton("Wish");
        wish.setToolTipText("Add to wish list");
        wish.addActionListener(e -> onWish.accept(product));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        buttons.add(add);
        buttons.add(wish);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(picture);
        add(Box.createVerticalStrut(8));
        add(name);
        add(category);
        add(Box.createVerticalStrut(4));
        add(price);
        add(stock);
        add(Box.createVerticalGlue());
        add(buttons);
    }

    private static String priceHtml(Product product) {
        if (product.onSale()) {
            return "<html><b style='font-size:15pt;color:#C0392B'>" + Money.format(product.priceIncVat())
                    + "</b> <s style='color:#8a8f9c'>" + Money.format(product.listPriceIncVat()) + "</s></html>";
        }
        return "<html><b style='font-size:15pt'>" + Money.format(product.priceIncVat()) + "</b></html>";
    }

    /** The picture with a sale badge, or a grey wash when the product cannot be bought. */
    static BufferedImage withBadge(Product product, boolean available) {
        BufferedImage base = ProductImages.image(product, PICTURE_W, PICTURE_H);
        BufferedImage copy = new BufferedImage(PICTURE_W, PICTURE_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.drawImage(base, 0, 0, null);
        if (!available) {
            g.setColor(new Color(255, 255, 255, 140));
            g.fillRoundRect(0, 0, PICTURE_W, PICTURE_H, 26, 26);
        }
        if (product.onSale()) {
            String text = "-" + product.getDiscountPercent() + "%";
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            int w = g.getFontMetrics().stringWidth(text) + 18;
            g.setColor(new Color(0xC0392B));
            g.fillRoundRect(PICTURE_W - w - 10, 10, w, 26, 14, 14);
            g.setColor(Color.WHITE);
            g.drawString(text, PICTURE_W - w - 1, 29);
        }
        g.dispose();
        return copy;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.CARD);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
        g.setColor(Theme.CARD_BORDER);
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
        g.dispose();
        super.paintComponent(graphics);
    }
}
