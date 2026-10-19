package shop.ui;

import shop.model.Category;
import shop.model.Product;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Original drawings of the products, made with Java2D on a 400 x 300 canvas. Each item is drawn from
 * simple shapes, so the shop needs no photographs. Products without a matching drawing get a picture for
 * their category.
 */
public final class ProductArt {

    private static final int W = 400;
    private static final int H = 300;

    private ProductArt() {
    }

    /** Which drawing to use, from the product's name (falls back to its category). */
    public static String keyFor(Product product) {
        String name = product.getName().toLowerCase(Locale.ROOT);
        String[][] words = {
            {"bread", "bread"}, {"flour", "flour"}, {"chocolate", "chocolate"}, {"tomato", "tin"}, {"egg", "eggs"},
            {"honey", "honey"}, {"speaker", "speaker"}, {"lamp", "lamp"}, {"charger", "charger"},
            {"mouse", "mouse"}, {"kettle", "kettle"}, {"dinner", "plates"}, {"plate", "plates"}, {"pan", "pan"}
        };
        for (String[] pair : words) {
            if (name.contains(pair[0])) {
                return pair[1];
            }
        }
        return switch (product.category()) {
            case FOOD -> "apple";
            case ELECTRICAL -> "bolt";
            case KITCHEN -> "pot";
        };
    }

    public static BufferedImage render(Product product, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // soft background in the category colour
        Color tint = backdrop(product.category());
        g.setClip(new RoundRectangle2D.Double(0, 0, width, height, 26, 26));
        g.setPaint(new GradientPaint(0, 0, tint.brighter(), width, height, tint));
        g.fillRect(0, 0, width, height);
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(new Ellipse2D.Double(-width * 0.2, -height * 0.5, width * 1.1, height * 1.1));

        double scale = Math.min(width / (double) W, height / (double) H);
        g.translate((width - W * scale) / 2, (height - H * scale) / 2);
        g.scale(scale, scale);
        draw(g, keyFor(product));
        g.dispose();
        return image;
    }

    private static Color backdrop(Category category) {
        return switch (category) {
            case FOOD -> new Color(0xCFE8D2);
            case ELECTRICAL -> new Color(0xCADBF2);
            case KITCHEN -> new Color(0xF2DDC4);
        };
    }

    // ---------- Drawings ----------

    private static void draw(Graphics2D g, String key) {
        shadow(g);
        switch (key) {
            case "bread" -> bread(g);
            case "flour" -> flour(g);
            case "chocolate" -> chocolate(g);
            case "tin" -> tin(g);
            case "eggs" -> eggs(g);
            case "honey" -> honey(g);
            case "speaker" -> speaker(g);
            case "lamp" -> lamp(g);
            case "charger" -> charger(g);
            case "mouse" -> mouse(g);
            case "kettle" -> kettle(g);
            case "plates" -> plates(g);
            case "pan" -> pan(g);
            case "apple" -> apple(g);
            case "bolt" -> bolt(g);
            default -> pot(g);
        }
    }

    private static void shadow(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 38));
        g.fill(new Ellipse2D.Double(80, 240, 240, 34));
    }

    private static void line(Graphics2D g, Color colour, float width) {
        g.setColor(colour);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    private static void bread(Graphics2D g) {
        Shape loaf = new RoundRectangle2D.Double(70, 120, 260, 120, 60, 60);
        Shape top = new Ellipse2D.Double(75, 70, 250, 120);
        g.setPaint(new GradientPaint(0, 70, new Color(0xE3A15A), 0, 240, new Color(0xB86B2B)));
        g.fill(loaf);
        g.fill(top);
        line(g, new Color(0x8A4E1E), 3f);
        g.draw(top);
        line(g, new Color(0xF6D9A8), 9f);
        for (int i = 0; i < 3; i++) {
            g.drawLine(140 + i * 55, 100, 165 + i * 55, 150);
        }
    }

    private static void flour(Graphics2D g) {
        Path2D bag = new Path2D.Double();
        bag.moveTo(115, 70);
        bag.lineTo(285, 70);
        bag.lineTo(300, 245);
        bag.lineTo(100, 245);
        bag.closePath();
        g.setPaint(new GradientPaint(100, 0, new Color(0xFBF6EA), 300, 0, new Color(0xE7DDC6)));
        g.fill(bag);
        line(g, new Color(0xC9BC9C), 3f);
        g.draw(bag);
        g.setColor(new Color(0xD9CDB0));
        g.fill(new Rectangle2D.Double(115, 70, 170, 22));
        line(g, new Color(0xB8AB8B), 3f);
        for (int x = 125; x < 285; x += 14) {
            g.drawLine(x, 70, x + 4, 92);
        }
        g.setColor(new Color(0xC0392B));
        g.fill(new RoundRectangle2D.Double(130, 130, 140, 70, 14, 14));
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        g.drawString("FLOUR", 148, 177);
    }

    private static void chocolate(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 60, new Color(0x6B3A1F), 0, 250, new Color(0x3E1F0D)));
        g.fill(new RoundRectangle2D.Double(110, 50, 180, 200, 16, 16));
        line(g, new Color(0x2B1408), 3f);
        for (int i = 1; i < 3; i++) {
            g.drawLine(110 + i * 60, 50, 110 + i * 60, 250);
        }
        for (int i = 1; i < 4; i++) {
            g.drawLine(110, 50 + i * 50, 290, 50 + i * 50);
        }
        g.setColor(new Color(255, 255, 255, 40));
        g.fill(new RoundRectangle2D.Double(116, 56, 40, 188, 12, 12));
        Path2D foil = new Path2D.Double();
        foil.moveTo(110, 200);
        foil.lineTo(290, 200);
        foil.lineTo(290, 250);
        foil.lineTo(110, 250);
        foil.closePath();
        g.setPaint(new GradientPaint(110, 200, new Color(0xDADFE6), 290, 250, new Color(0x9AA3AF)));
        g.fill(foil);
        g.setColor(new Color(0xD4A017));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        g.drawString("MILK", 160, 232);
    }

    private static void tin(Graphics2D g) {
        g.setPaint(new GradientPaint(120, 0, new Color(0xE74C3C), 280, 0, new Color(0xA93226)));
        g.fill(new Rectangle2D.Double(120, 80, 160, 160));
        g.setPaint(new GradientPaint(120, 0, new Color(0xD5D8DC), 280, 0, new Color(0x909497)));
        g.fill(new Ellipse2D.Double(120, 62, 160, 36));
        g.fill(new Ellipse2D.Double(120, 222, 160, 36));
        g.setColor(new Color(0xA93226));
        g.fill(new Rectangle2D.Double(120, 82, 160, 150));
        g.setColor(new Color(0xFDEBD0));
        g.fill(new RoundRectangle2D.Double(135, 120, 130, 80, 20, 20));
        g.setColor(new Color(0xE74C3C));
        g.fill(new Ellipse2D.Double(170, 130, 60, 60));
        g.setColor(new Color(0x27AE60));
        g.fill(new Ellipse2D.Double(190, 125, 20, 12));
    }

    private static void eggs(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 140, new Color(0xC9B79C), 0, 250, new Color(0x9C8A70)));
        g.fill(new RoundRectangle2D.Double(60, 140, 280, 110, 24, 24));
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                double x = 82 + col * 84;
                double y = 100 + row * 56;
                g.setColor(new Color(0x00000020, true));
                g.fill(new Ellipse2D.Double(x + 4, y + 30, 52, 16));
                g.setPaint(new GradientPaint((float) x, (float) y, new Color(0xFFF8E7), (float) x + 50,
                        (float) y + 60, new Color(0xE9D8B6)));
                g.fill(new Ellipse2D.Double(x, y, 56, 70));
            }
        }
        g.setPaint(new GradientPaint(0, 150, new Color(0xD7C7AB), 0, 250, new Color(0xB0A085)));
        g.fill(new RoundRectangle2D.Double(60, 175, 280, 75, 24, 24));
        line(g, new Color(0x8C7B62), 3f);
        g.draw(new RoundRectangle2D.Double(60, 175, 280, 75, 24, 24));
    }

    private static void honey(Graphics2D g) {
        g.setPaint(new GradientPaint(100, 0, new Color(0xF6B93B), 300, 0, new Color(0xD68910)));
        g.fill(new RoundRectangle2D.Double(110, 90, 180, 160, 50, 50));
        g.setColor(new Color(255, 255, 255, 60));
        g.fill(new RoundRectangle2D.Double(122, 105, 22, 120, 14, 14));
        g.setColor(new Color(0x7E5109));
        g.fill(new RoundRectangle2D.Double(125, 60, 150, 42, 12, 12));
        g.setColor(new Color(0xFDF2D0));
        g.fill(new RoundRectangle2D.Double(130, 135, 140, 80, 16, 16));
        g.setColor(new Color(0xD68910));
        Path2D hex = new Path2D.Double();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(60 * i - 30);
            double x = 200 + 28 * Math.cos(a);
            double y = 175 + 28 * Math.sin(a);
            if (i == 0) {
                hex.moveTo(x, y);
            } else {
                hex.lineTo(x, y);
            }
        }
        hex.closePath();
        g.fill(hex);
    }

    private static void speaker(Graphics2D g) {
        g.setPaint(new GradientPaint(130, 0, new Color(0x4B5563), 270, 0, new Color(0x1F2937)));
        g.fill(new RoundRectangle2D.Double(130, 60, 140, 190, 60, 60));
        g.setColor(new Color(255, 255, 255, 40));
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 6; col++) {
                g.fill(new Ellipse2D.Double(152 + col * 19 + (row % 2) * 9, 120 + row * 14, 5, 5));
            }
        }
        g.setColor(new Color(0x3B82F6));
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(150, 74, 100, 40, 0, 180, Arc2D.OPEN));
        g.setColor(new Color(0x60A5FA));
        g.fill(new Ellipse2D.Double(190, 90, 20, 20));
    }

    private static void lamp(Graphics2D g) {
        g.setColor(new Color(0x374151));
        g.fill(new Ellipse2D.Double(110, 225, 120, 26));
        line(g, new Color(0x4B5563), 9f);
        g.drawLine(170, 232, 150, 150);
        g.drawLine(150, 150, 235, 105);
        Path2D head = new Path2D.Double();
        head.moveTo(215, 75);
        head.lineTo(290, 120);
        head.lineTo(250, 135);
        head.lineTo(205, 100);
        head.closePath();
        g.setPaint(new GradientPaint(215, 75, new Color(0xF3F4F6), 290, 135, new Color(0x9CA3AF)));
        g.fill(head);
        g.setPaint(new RadialGradientPaint(265, 145, 70, new float[] {0f, 1f},
                new Color[] {new Color(255, 236, 140, 200), new Color(255, 236, 140, 0)}));
        g.fill(new Ellipse2D.Double(195, 90, 140, 130));
        g.setColor(new Color(0xFEF3C7));
        g.fill(new Ellipse2D.Double(250, 125, 22, 14));
    }

    private static void charger(Graphics2D g) {
        g.setColor(new Color(0xB0B7C3));
        g.fill(new RoundRectangle2D.Double(165, 60, 14, 40, 4, 4));
        g.fill(new RoundRectangle2D.Double(221, 60, 14, 40, 4, 4));
        g.setPaint(new GradientPaint(130, 90, new Color(0xFFFFFF), 270, 230, new Color(0xD9DEE7)));
        g.fill(new RoundRectangle2D.Double(130, 95, 140, 120, 30, 30));
        line(g, new Color(0xC3CAD6), 3f);
        g.draw(new RoundRectangle2D.Double(130, 95, 140, 120, 30, 30));
        g.setColor(new Color(0x3B82F6));
        g.fill(new RoundRectangle2D.Double(180, 205, 40, 14, 6, 6));
        g.setColor(new Color(0x111827));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        g.drawString("65W", 164, 165);
        line(g, new Color(0x374151), 8f);
        Path2D cable = new Path2D.Double();
        cable.moveTo(200, 215);
        cable.curveTo(200, 270, 300, 230, 330, 270);
        g.draw(cable);
    }

    private static void mouse(Graphics2D g) {
        g.setPaint(new GradientPaint(130, 70, new Color(0xF9FAFB), 270, 250, new Color(0xC7CDD8)));
        g.fill(new RoundRectangle2D.Double(140, 60, 120, 190, 100, 110));
        line(g, new Color(0x9CA3AF), 3f);
        g.draw(new RoundRectangle2D.Double(140, 60, 120, 190, 100, 110));
        g.drawLine(200, 62, 200, 140);
        g.drawLine(142, 140, 258, 140);
        g.setColor(new Color(0x3B82F6));
        g.fill(new RoundRectangle2D.Double(192, 84, 16, 34, 8, 8));
    }

    private static void kettle(Graphics2D g) {
        Path2D body = new Path2D.Double();
        body.moveTo(120, 240);
        body.lineTo(280, 240);
        body.lineTo(265, 110);
        body.lineTo(135, 110);
        body.closePath();
        g.setPaint(new GradientPaint(120, 0, new Color(0xE5E7EB), 280, 0, new Color(0x8D95A3)));
        g.fill(body);
        g.setColor(new Color(0x111827));
        g.fill(new RoundRectangle2D.Double(122, 224, 156, 20, 8, 8));
        g.setPaint(new GradientPaint(0, 85, new Color(0xF3F4F6), 0, 112, new Color(0xB5BBC6)));
        g.fill(new RoundRectangle2D.Double(140, 88, 120, 28, 16, 16));
        g.setColor(new Color(0x1F2937));
        g.fill(new Ellipse2D.Double(190, 78, 20, 14));
        Path2D spout = new Path2D.Double();
        spout.moveTo(135, 130);
        spout.lineTo(95, 105);
        spout.lineTo(100, 98);
        spout.lineTo(135, 118);
        spout.closePath();
        g.setColor(new Color(0xB5BBC6));
        g.fill(spout);
        line(g, new Color(0x1F2937), 14f);
        g.draw(new Arc2D.Double(235, 100, 80, 120, -85, 170, Arc2D.OPEN));
        g.setColor(new Color(0x3B82F6));
        g.fill(new Ellipse2D.Double(190, 205, 14, 14));
    }

    private static void plates(Graphics2D g) {
        for (int i = 0; i < 3; i++) {
            double y = 170 - i * 28;
            g.setPaint(new GradientPaint(80, (float) y, Color.WHITE, 320, (float) y + 60, new Color(0xE2E6ED)));
            g.fill(new Ellipse2D.Double(80, y, 240, 80));
            line(g, new Color(0x2E6DB4), 5f);
            g.draw(new Ellipse2D.Double(80, y, 240, 80));
            g.setColor(new Color(0xEEF1F6));
            g.fill(new Ellipse2D.Double(112, y + 14, 176, 52));
            line(g, new Color(0xB8C2D3), 2f);
            g.draw(new Ellipse2D.Double(112, y + 14, 176, 52));
        }
    }

    private static void pan(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 60, new Color(0x4B5563), 0, 240, new Color(0x111827)));
        g.fill(new Ellipse2D.Double(60, 70, 220, 170));
        g.setColor(new Color(0x1F2937));
        g.fill(new Ellipse2D.Double(78, 84, 184, 140));
        g.setColor(new Color(255, 255, 255, 40));
        g.fill(new Ellipse2D.Double(96, 98, 70, 36));
        g.setPaint(new GradientPaint(270, 150, new Color(0x7C4A21), 380, 180, new Color(0x4E2A0E)));
        g.fill(new RoundRectangle2D.Double(268, 148, 110, 30, 20, 20));
        g.setColor(new Color(0xCBD5E1));
        g.fill(new Ellipse2D.Double(282, 156, 12, 12));
    }

    private static void apple(Graphics2D g) {
        g.setPaint(new GradientPaint(150, 90, new Color(0xE74C3C), 260, 250, new Color(0x922B21)));
        g.fill(new Ellipse2D.Double(105, 90, 100, 150));
        g.fill(new Ellipse2D.Double(195, 90, 100, 150));
        g.setColor(new Color(0x5D4037));
        g.fill(new RoundRectangle2D.Double(194, 60, 12, 40, 6, 6));
        g.setColor(new Color(0x27AE60));
        g.fill(new Ellipse2D.Double(205, 58, 60, 28));
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(new Ellipse2D.Double(125, 110, 24, 50));
    }

    private static void bolt(Graphics2D g) {
        g.setColor(new Color(0x1E3A8A));
        g.fill(new Ellipse2D.Double(110, 40, 180, 180));
        Path2D bolt = new Path2D.Double();
        bolt.moveTo(215, 55);
        bolt.lineTo(140, 150);
        bolt.lineTo(192, 150);
        bolt.lineTo(175, 230);
        bolt.lineTo(262, 120);
        bolt.lineTo(208, 120);
        bolt.closePath();
        g.setColor(new Color(0xFBBF24));
        g.fill(bolt);
    }

    private static void pot(Graphics2D g) {
        g.setPaint(new GradientPaint(100, 0, new Color(0xB45F2B), 300, 0, new Color(0x7C3F16)));
        g.fill(new RoundRectangle2D.Double(105, 110, 190, 130, 30, 30));
        g.setPaint(new GradientPaint(0, 85, new Color(0xD9A066), 0, 118, new Color(0xB45F2B)));
        g.fill(new RoundRectangle2D.Double(95, 92, 210, 28, 14, 14));
        g.setColor(new Color(0x4B5563));
        g.fill(new RoundRectangle2D.Double(55, 135, 56, 18, 10, 10));
        g.fill(new RoundRectangle2D.Double(289, 135, 56, 18, 10, 10));
    }
}
