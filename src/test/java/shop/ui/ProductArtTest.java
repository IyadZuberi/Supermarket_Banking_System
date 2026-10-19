package shop.ui;

import org.junit.jupiter.api.Test;
import shop.model.ElectricalProduct;
import shop.model.Product;

import java.awt.image.BufferedImage;

import static bank.model.Money.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ProductArtTest {

    private static Product product(String name) {
        return new ElectricalProduct(name, "d", 1, of("1"), of("2"), 5, 1, 10, 12);
    }

    @Test
    void namedProductsGetTheirOwnDrawingAndOthersAFallback() {
        assertEquals("speaker", ProductArt.keyFor(product("Smart Speaker")));
        assertEquals("bolt", ProductArt.keyFor(product("Mystery gadget")));
    }

    @Test
    void renderedPictureHasTheRequestedSizeAndIsNotBlank() {
        BufferedImage image = ProductArt.render(product("Desk Lamp"), 208, 148);
        assertEquals(208, image.getWidth());
        assertEquals(148, image.getHeight());
        assertNotEquals(image.getRGB(5, 5), image.getRGB(104, 100));
    }
}
