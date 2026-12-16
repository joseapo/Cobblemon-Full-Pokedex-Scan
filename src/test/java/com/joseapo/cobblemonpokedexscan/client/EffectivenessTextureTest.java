package com.joseapo.cobblemonpokedexscan.client;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class EffectivenessTextureTest {
    @Test
    void effectivenessIconIsAvailableWithBothButtonStates() throws Exception {
        String path = "/assets/cobblemon_full_pokedex_scan/textures/gui/pokedex/effectiveness_tab.png";
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream, "Custom icon must be packaged under its exact resource identifier");
            BufferedImage image = ImageIO.read(stream);
            assertNotNull(image, "Icon must be a readable PNG");
            assertEquals(16, image.getWidth());
            assertEquals(32, image.getHeight());
            assertTrue(image.getColorModel().hasAlpha());
            for (int offset : new int[] {0, 16}) {
                assertEquals(255, image.getRGB(7, offset + 7) >>> 24);
                assertEquals(0, image.getRGB(0, offset) >>> 24);
            }
            assertNotEquals(image.getRGB(3, 3), image.getRGB(3, 19));
        }
    }
}
