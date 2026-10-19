package shop.ui;

import shop.service.ShopDemo;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** The owner's window: products, stock and orders, suppliers, and the shop's bank account. */
public final class OwnerFrame extends JFrame {

    public OwnerFrame(ShopContext context, String dataLocation) {
        super(context.shop().getName() + " - Owner");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                context.changed();
                dispose();
                System.exit(0);
            }
        });

        // deliveries that arrived while the shop was closed
        context.shop().receiveDueOrders();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", new DashboardPanel(context));
        tabs.addTab("Products", new ProductsPanel(context));
        tabs.addTab("Stock and orders", new StockPanel(context));
        tabs.addTab("Suppliers", new SuppliersPanel(context));
        tabs.addTab("Sales", new SalesPanel(context));
        tabs.addTab("Shop account", new ShopAccountPanel(context));

        JLabel status = new JLabel("Signed in as " + context.user().getUsername() + " (Owner)   |   Data: "
                + dataLocation);
        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        setJMenuBar(menu(context));
        add(tabs, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setSize(1100, 660);
        setLocationRelativeTo(null);
    }

    private JMenuBar menu(ShopContext context) {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem demo = new JMenuItem("Load demo data");
        demo.addActionListener(e -> {
            if (!context.shop().products().isEmpty() || !context.shop().suppliers().isEmpty()) {
                Ui.info(this, "Demo data can only be loaded into an empty shop.");
                return;
            }
            context.attempt(this, () -> ShopDemo.populate(context.shop()));
            Ui.info(this, "Demo data loaded. A demo customer exists:\nusername: " + ShopDemo.DEMO_USERNAME
                    + "\npassword: " + ShopDemo.DEMO_PASSWORD);
        });
        JMenuItem exit = new JMenuItem("Save and exit");
        exit.addActionListener(e -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));
        file.add(demo);
        file.addSeparator();
        file.add(exit);
        bar.add(file);
        return bar;
    }
}
