package shop.ui;

import bank.model.AuditEntry;
import bank.model.Money;
import shop.model.Product;
import shop.service.Shop;
import shop.ui.chart.BarChart;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** The owner's home screen: key figures, best sellers, what needs attention, and recent activity. */
final class DashboardPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm");

    private final ShopContext context;
    private final JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
    private final BarChart chart = new BarChart();
    private final JPanel attention = new JPanel();
    private final JPanel activity = new JPanel();

    DashboardPanel(ShopContext context) {
        super(new BorderLayout(0, 12));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        setBackground(Theme.BACKGROUND);
        cards.setOpaque(false);
        for (JPanel list : new JPanel[] {attention, activity}) {
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            list.setOpaque(false);
        }

        JPanel side = new JPanel(new GridLayout(2, 1, 0, 12));
        side.setOpaque(false);
        side.add(new Card("Needs attention", attention));
        side.add(new Card("Recent activity", activity));

        JPanel middle = new JPanel(new GridBagLayout());
        middle.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridx = 0;
        c.weightx = 0.55;
        c.insets = new Insets(0, 0, 0, 12);
        middle.add(new Card("Best sellers (sales including VAT)", chart), c);
        c.gridx = 1;
        c.weightx = 0.45;
        c.insets = new Insets(0, 0, 0, 0);
        middle.add(side, c);

        add(cards, BorderLayout.NORTH);
        add(middle, BorderLayout.CENTER);
        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        Shop shop = context.shop();
        cards.removeAll();
        cards.add(Card.figure("Sales to date", Money.format(shop.salesTotal()), Theme.POSITIVE));
        cards.add(Card.figure("Items sold", String.valueOf(shop.unitsSold()), Theme.ACCENT_DARK));
        cards.add(Card.figure("Stock value (at cost)", Money.format(shop.stockValueAtCost()), Theme.ACCENT_DARK));
        cards.add(Card.figure("Shop account", Money.format(shop.shopAccount().getBalance()),
                shop.shopAccount().getBalance().signum() > 0 ? Theme.POSITIVE : Theme.NEGATIVE));
        cards.revalidate();
        cards.repaint();

        List<BarChart.Bar> bars = new ArrayList<>();
        Color[] colours = {Theme.ACCENT, new Color(0x16A085), new Color(0xE67E22), new Color(0x8E44AD),
            new Color(0xC0392B)};
        int i = 0;
        for (Shop.ProductSales sales : shop.topSellers(5)) {
            String label = sales.name().length() > 12 ? sales.name().substring(0, 11) + "." : sales.name();
            bars.add(new BarChart.Bar(label, sales.revenue(), colours[i++ % colours.length]));
        }
        chart.setBars(bars);

        attention.removeAll();
        List<Product> low = shop.lowStock();
        if (low.isEmpty()) {
            attention.add(muted("Everything is above its minimum stock level."));
        }
        for (Product product : low) {
            int onOrder = shop.onOrder(product.getId());
            attention.add(line("<b>" + escape(product.getName()) + "</b>: " + product.getStock() + " left (minimum "
                    + product.getMinStock() + ")" + (onOrder > 0 ? ", " + onOrder + " on order" : ", reorder")));
        }
        attention.revalidate();
        attention.repaint();

        activity.removeAll();
        List<AuditEntry> log = shop.bank().auditLog();
        if (log.isEmpty()) {
            activity.add(muted("Nothing has happened yet."));
        }
        for (int n = log.size() - 1; n >= Math.max(0, log.size() - 6); n--) {
            AuditEntry entry = log.get(n);
            activity.add(line("<b>" + entry.time().format(TIME) + "</b>  " + escape(entry.user()) + ": "
                    + escape(entry.action())));
        }
        activity.add(Box.createVerticalGlue());
        activity.revalidate();
        activity.repaint();
    }

    private static JLabel line(String html) {
        JLabel label = new JLabel("<html>" + html + "</html>");
        label.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        return label;
    }

    private static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(Theme.MUTED);
        return label;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
