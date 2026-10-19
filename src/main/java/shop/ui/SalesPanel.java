package shop.ui;

import shop.model.Receipt;
import shop.service.SalesExporter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** Every sale made, newest first, with the receipt for each and a CSV export. */
final class SalesPanel extends JPanel {

    private final ShopContext context;
    private final RowTableModel<Receipt> model;
    private final JTable table;

    SalesPanel(ShopContext context) {
        super(new BorderLayout(10, 10));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        model = new RowTableModel<>(new String[] {"Receipt", "Date", "Customer", "Items", "Total"},
                List.<Function<Receipt, Object>>of(
                        Receipt::reference,
                        Receipt::getDate,
                        Receipt::getUsername,
                        r -> r.lines().stream().mapToInt(Receipt.Line::quantity).sum(),
                        Receipt::total));
        table = Ui.table(model, 3);
        Ui.money(table, 4);

        JButton view = new JButton("View receipt");
        JButton export = new JButton("Export all sales (CSV)");
        view.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                Ui.info(this, "Select a receipt first.");
                return;
            }
            show(model.rowAt(table.convertRowIndexToModel(row)));
        });
        export.addActionListener(e -> export());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(view);
        buttons.add(export);

        add(Ui.scroll(table, 900, 380), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        List<Receipt> newestFirst = new ArrayList<>(context.shop().receipts());
        Collections.reverse(newestFirst);
        model.setRows(newestFirst);
    }

    private void show(Receipt receipt) {
        JTextArea text = new JTextArea(ReceiptText.format(context.shop().getName(), receipt), 16, 56);
        text.setEditable(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JDialog dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), receipt.reference(),
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.add(new JScrollPane(text));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void export() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("sales.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.writeString(chooser.getSelectedFile().toPath(), SalesExporter.toCsv(context.shop().receipts()),
                    StandardCharsets.UTF_8);
            Ui.info(this, "Saved " + chooser.getSelectedFile().getName());
        } catch (IOException e) {
            Ui.error(this, "Could not save the file: " + e.getMessage());
        }
    }
}
