package shop.ui;

import shop.model.Product;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Supplies the picture for a product: the owner's own image if one was added, otherwise the drawn picture.
 * Pictures are cached by product, size and image file so tables and grids stay fast.
 */
public final class ProductImages {

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static Path imageFolder;

    private ProductImages() {
    }

    /** Where owner-supplied images are kept. */
    public static void setImageFolder(Path folder) {
        imageFolder = folder;
        CACHE.clear();
    }

    public static Path imageFolder() {
        return imageFolder;
    }

    public static ImageIcon icon(Product product, int width, int height) {
        return new ImageIcon(image(product, width, height));
    }

    public static BufferedImage image(Product product, int width, int height) {
        String key = product.getId() + "|" + product.getName() + "|" + product.getImageFile() + "|" + width + "x"
                + height;
        return CACHE.computeIfAbsent(key, k -> create(product, width, height));
    }

    /** Forget cached pictures, for example after a product's image was changed. */
    public static void clearCache() {
        CACHE.clear();
    }

    private static BufferedImage create(Product product, int width, int height) {
        BufferedImage custom = loadCustom(product, width, height);
        return custom != null ? custom : ProductArt.render(product, width, height);
    }

    private static BufferedImage loadCustom(Product product, int width, int height) {
        if (product.getImageFile() == null || imageFolder == null) {
            return null;
        }
        Path file = imageFolder.resolve(product.getImageFile()).normalize();
        if (!file.startsWith(imageFolder.normalize()) || !Files.isRegularFile(file)) {
            return null;
        }
        try {
            BufferedImage source = ImageIO.read(file.toFile());
            if (source == null) {
                return null;
            }
            BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setClip(new RoundRectangle2D.Double(0, 0, width, height, 26, 26));
            // fill the frame, cropping the edges rather than stretching
            double scale = Math.max(width / (double) source.getWidth(), height / (double) source.getHeight());
            int drawW = (int) Math.round(source.getWidth() * scale);
            int drawH = (int) Math.round(source.getHeight() * scale);
            g.drawImage(source, (width - drawW) / 2, (height - drawH) / 2, drawW, drawH, null);
            g.dispose();
            return out;
        } catch (IOException e) {
            return null;
        }
    }
}
