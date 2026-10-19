package shop.ui;

import bank.model.Address;
import shop.model.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Function;

/** The companies the shop buys from. */
final class SuppliersPanel extends JPanel {

    private final ShopContext context;
    private final RowTableModel<Supplier> model;
    private final JTable table;

    SuppliersPanel(ShopContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        model = new RowTableModel<>(new String[] {"ID", "Name", "Phone", "Address"},
                List.<Function<Supplier, Object>>of(
                        Supplier::getId,
                        Supplier::getName,
                        Supplier::getPhone,
                        s -> s.getAddress().oneLine()));
        table = Ui.table(model, 0);
        table.getColumnModel().getColumn(3).setPreferredWidth(360);

        JButton add = new JButton("Add supplier");
        JButton edit = new JButton("Edit");
        JButton remove = new JButton("Remove");
        add.addActionListener(e -> edit(null));
        edit.addActionListener(e -> selected(this::edit));
        remove.addActionListener(e -> selected(s -> {
            if (ShopContext.confirm(this, "Remove supplier " + s.getName() + "?")) {
                context.attempt(this, "Removed supplier " + s.getName(), () -> context.shop().removeSupplier(s.getId()));
            }
        }));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(edit);
        buttons.add(remove);

        add(Ui.scroll(table, 900, 320), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        context.onChange(this::reload);
        reload();
    }

    private void reload() {
        model.setRows(context.shop().suppliers());
    }

    private void selected(java.util.function.Consumer<Supplier> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Select a supplier first.");
            return;
        }
        action.accept(model.rowAt(table.convertRowIndexToModel(row)));
    }

    private void edit(Supplier existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.getName(), 20);
        JTextField phone = new JTextField(existing == null ? "" : existing.getPhone(), 20);
        Address a = existing == null ? Address.empty() : existing.getAddress();
        JTextField line1 = new JTextField(a.line1(), 20);
        JTextField town = new JTextField(a.town(), 20);
        JTextField postCode = new JTextField(a.postCode(), 20);
        var form = Ui.form(new String[] {"Name", "Phone", "Address line", "Town", "Post code"},
                new javax.swing.JComponent[] {name, phone, line1, town, postCode});
        int choice = JOptionPane.showConfirmDialog(this, form, existing == null ? "Add supplier" : "Edit supplier",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        Address address = new Address(line1.getText().trim(), "", town.getText().trim(), postCode.getText().trim(),
                "UK");
        context.attempt(this, (existing == null ? "Added supplier " : "Updated supplier ") + name.getText().trim(), () -> {
            if (existing == null) {
                context.shop().addSupplier(new Supplier(name.getText(), phone.getText(), address));
            } else {
                existing.update(name.getText(), phone.getText(), address);
            }
        });
    }
}
