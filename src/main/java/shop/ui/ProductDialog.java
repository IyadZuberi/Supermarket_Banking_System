package shop.ui;

import bank.model.Money;
import bank.model.ValidationException;
import shop.model.Category;
import shop.model.ElectricalProduct;
import shop.model.FoodProduct;
import shop.model.KitchenProduct;
import shop.model.Product;
import shop.model.Supplier;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Locale;

/** Add a product or edit an existing one. The fields shown depend on the category. */
final class ProductDialog extends JDialog {

    private final JComboBox<Category> category = new JComboBox<>(Category.values());
    private final JTextField name = new JTextField(22);
    private final JTextField description = new JTextField(22);
    private final JComboBox<Supplier> supplier = new JComboBox<>();
    private final JTextField costPrice = new JTextField("0.00", 22);
    private final JTextField priceExVat = new JTextField("0.00", 22);
    private final JTextField discount = new JTextField("0", 22);
    private final JTextField stock = new JTextField("0", 22);
    private final JTextField minStock = new JTextField("5", 22);
    private final JTextField maxStock = new JTextField("50", 22);
    private final JTextField weight = new JTextField("500", 22);
    private final JTextField soldBy = new JTextField(22);
    private final JTextField useBy = new JTextField(22);
    private final JCheckBox luxury = new JCheckBox("Luxury item (standard VAT)");
    private final JTextField guarantee = new JTextField("12", 22);
    private final JTextField material = new JTextField("", 22);
    private final JLabel imageName = new JLabel("Drawn picture");
    private final JCheckBox removeImage = new JCheckBox("Go back to the drawn picture");

    private final ShopContext context;
    private final Product existing;
    private File chosenImage;

    ProductDialog(Component parent, ShopContext context, Product existing) {
        super(javax.swing.SwingUtilities.getWindowAncestor(parent), existing == null ? "Add product" : "Edit product",
                ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existing = existing;
        context.shop().suppliers().forEach(supplier::addItem);
        LocalDate today = context.shop().today();
        soldBy.setText(today.plusDays(7).toString());
        useBy.setText(today.plusDays(10).toString());

        if (existing != null) {
            category.setSelectedItem(existing.category());
            category.setEnabled(false);
            name.setText(existing.getName());
            description.setText(existing.getDescription());
            for (int i = 0; i < supplier.getItemCount(); i++) {
                if (supplier.getItemAt(i).getId() == existing.getSupplierId()) {
                    supplier.setSelectedIndex(i);
                }
            }
            costPrice.setText(existing.getCostPrice().toPlainString());
            priceExVat.setText(existing.getPriceExVat().toPlainString());
            discount.setText(String.valueOf(existing.getDiscountPercent()));
            stock.setText(String.valueOf(existing.getStock()));
            minStock.setText(String.valueOf(existing.getMinStock()));
            maxStock.setText(String.valueOf(existing.getMaxStock()));
            if (existing instanceof FoodProduct food) {
                weight.setText(String.valueOf(food.getWeightGrams()));
                soldBy.setText(food.getSoldBy().toString());
                useBy.setText(food.getUseBy().toString());
                luxury.setSelected(food.isLuxury());
            }
            if (existing instanceof ElectricalProduct electrical) {
                guarantee.setText(String.valueOf(electrical.getGuaranteeMonths()));
            }
            if (existing instanceof KitchenProduct kitchen) {
                material.setText(kitchen.getMaterial());
            }
            if (existing.getImageFile() != null) {
                imageName.setText(existing.getImageFile());
            }
        }
        category.addActionListener(e -> updateVisibleFields());

        JButton choose = new JButton("Choose image...");
        choose.addActionListener(e -> chooseImage());
        JPanel imageRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        imageRow.add(choose);
        imageRow.add(imageName);
        JPanel imageBox = new JPanel(new BorderLayout());
        imageBox.add(imageRow, BorderLayout.NORTH);
        if (existing != null && existing.getImageFile() != null) {
            imageBox.add(removeImage, BorderLayout.SOUTH);
        }

        add(Ui.form(new String[] {"Category", "Name", "Description", "Supplier", "Cost price (£)",
                        "Selling price excl. VAT (£)", "Sale discount (%)", "Stock now", "Minimum stock",
                        "Maximum stock", "Weight (g)", "Sold by (YYYY-MM-DD)", "Use by (YYYY-MM-DD)", "",
                        "Guarantee (months)", "Material", "Picture"},
                new JComponent[] {category, name, description, supplier, costPrice, priceExVat, discount, stock,
                    minStock, maxStock, weight, soldBy, useBy, luxury, guarantee, material, imageBox}),
                BorderLayout.CENTER);

        JButton save = new JButton("Save");
        JButton cancel = new JButton("Cancel");
        save.addActionListener(e -> save());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        updateVisibleFields();
        pack();
        setLocationRelativeTo(parent);
    }

    private void chooseImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Pictures (PNG, JPEG, GIF)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            chosenImage = chooser.getSelectedFile();
            imageName.setText(chosenImage.getName());
        }
    }

    private void updateVisibleFields() {
        Category selected = (Category) category.getSelectedItem();
        boolean food = selected == Category.FOOD;
        boolean electrical = selected == Category.ELECTRICAL || selected == Category.KITCHEN;
        for (JComponent field : new JComponent[] {weight, soldBy, useBy, luxury}) {
            field.setEnabled(food);
        }
        guarantee.setEnabled(electrical);
        material.setEnabled(selected == Category.KITCHEN);
        stock.setEnabled(existing == null);       // stock changes through orders and sales afterwards
    }

    /** Copies the chosen picture into the shop's images folder and returns its stored name. */
    private String storeImage(Product product) {
        Path folder = ProductImages.imageFolder();
        if (folder == null) {
            throw new ValidationException("The shop has no images folder, so the picture cannot be saved.");
        }
        try {
            if (ImageIO.read(chosenImage) == null) {
                throw new ValidationException("That file is not a picture the shop can read.");
            }
            Files.createDirectories(folder);
            String lower = chosenImage.getName().toLowerCase(Locale.ROOT);
            String extension = lower.contains(".") ? lower.substring(lower.lastIndexOf('.')) : ".png";
            String stored = "product-" + product.getId() + "-" + System.currentTimeMillis() + extension;
            Files.copy(chosenImage.toPath(), folder.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
            return stored;
        } catch (IOException e) {
            throw new ValidationException("Could not read or save the picture: " + e.getMessage());
        }
    }

    private void save() {
        Supplier chosen = (Supplier) supplier.getSelectedItem();
        if (chosen == null) {
            Ui.error(this, "Add a supplier first.");
            return;
        }
        String audit = (existing == null ? "Added product " : "Updated product ") + name.getText().trim();
        boolean ok = context.attempt(this, audit, () -> {
            var cost = Money.parse(costPrice.getText());
            var price = Money.parse(priceExVat.getText());
            int min = Integer.parseInt(minStock.getText().trim());
            int max = Integer.parseInt(maxStock.getText().trim());
            int percent = Integer.parseInt(discount.getText().trim());
            Category selected = (Category) category.getSelectedItem();
            Product saved;
            if (existing == null) {
                int startStock = Integer.parseInt(stock.getText().trim());
                Product product = switch (selected) {
                    case FOOD -> new FoodProduct(name.getText(), description.getText(), chosen.getId(), cost, price,
                            startStock, min, max, Integer.parseInt(weight.getText().trim()),
                            LocalDate.parse(useBy.getText().trim()), LocalDate.parse(soldBy.getText().trim()),
                            luxury.isSelected());
                    case ELECTRICAL -> new ElectricalProduct(name.getText(), description.getText(), chosen.getId(),
                            cost, price, startStock, min, max, Integer.parseInt(guarantee.getText().trim()));
                    case KITCHEN -> new KitchenProduct(name.getText(), description.getText(), chosen.getId(), cost,
                            price, startStock, min, max, Integer.parseInt(guarantee.getText().trim()),
                            material.getText());
                };
                product.setDiscountPercent(percent);
                saved = context.shop().addProduct(product);
            } else {
                existing.updateCommon(name.getText(), description.getText(), chosen.getId(), cost, price, min, max);
                existing.setDiscountPercent(percent);
                if (existing instanceof FoodProduct food) {
                    food.setFoodDetails(Integer.parseInt(weight.getText().trim()),
                            LocalDate.parse(useBy.getText().trim()), LocalDate.parse(soldBy.getText().trim()),
                            luxury.isSelected());
                }
                if (existing instanceof ElectricalProduct electrical) {
                    electrical.setGuaranteeMonths(Integer.parseInt(guarantee.getText().trim()));
                }
                if (existing instanceof KitchenProduct kitchen) {
                    kitchen.setMaterial(material.getText());
                }
                saved = existing;
            }
            if (chosenImage != null) {
                saved.setImageFile(storeImage(saved));
            } else if (removeImage.isSelected()) {
                saved.setImageFile(null);
            }
            ProductImages.clearCache();
        });
        if (ok) {
            dispose();
        }
    }
}
