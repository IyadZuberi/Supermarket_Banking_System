package shop.ui;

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

/** The customer's window: shop, wish list, basket and their account. */
public final class CustomerFrame extends JFrame {

    public CustomerFrame(ShopContext context, String dataLocation) {
        super(context.shop().getName());
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                context.changed();
                dispose();
                System.exit(0);
            }
        });

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Shop", new StorePanel(context));
        tabs.addTab("Wish list", new WishlistPanel(context));
        tabs.addTab("Basket", new BasketPanel(context));
        tabs.addTab("My account", new MyAccountPanel(context));

        JLabel status = new JLabel("Signed in as " + context.user().getUsername() + "   |   Data: " + dataLocation);
        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem exit = new JMenuItem("Save and exit");
        exit.addActionListener(e -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));
        file.add(exit);
        bar.add(file);
        setJMenuBar(bar);

        add(tabs, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setSize(1000, 640);
        setLocationRelativeTo(null);
    }
}
