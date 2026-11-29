package io.github.ghosthack.microhm.app.ui;

import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins the session list boundary's shape: the usual one-pixel insets on every
 * side, paint on the top/right/bottom edges, and nothing on the left edge, which
 * sits flush against the window edge where the platform draws its own outline —
 * painting there stacks onto that outline and reads darker than the rest of the
 * boundary.
 */
final class SidebarScrollBorderTest {

    private static final int SIZE = 21;

    @Test
    void keepsOnePixelInsetsOnEverySide() {
        Border border = MainWindow.sidebarScrollBorder(Color.WHITE);
        assertEquals(new Insets(1, 1, 1, 1), border.getBorderInsets(new JPanel()));
    }

    @Test
    void paintsEveryEdgeExceptTheLeft() {
        BufferedImage painted = paintBorder(MainWindow.sidebarScrollBorder(Color.WHITE));
        int black = Color.BLACK.getRGB();
        int white = Color.WHITE.getRGB();
        for (int y = 0; y < SIZE; y++) {
            assertEquals(black, painted.getRGB(0, y), "left edge stays unpainted at y=" + y);
            assertEquals(white, painted.getRGB(SIZE - 1, y), "right edge painted at y=" + y);
        }
        for (int x = 1; x < SIZE; x++) {
            assertEquals(white, painted.getRGB(x, 0), "top edge painted at x=" + x);
            assertEquals(white, painted.getRGB(x, SIZE - 1), "bottom edge painted at x=" + x);
        }
        assertEquals(black, painted.getRGB(0, 0), "top-left corner stays unpainted");
        assertEquals(black, painted.getRGB(0, SIZE - 1), "bottom-left corner stays unpainted");
    }

    private static BufferedImage paintBorder(Border border) {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, SIZE, SIZE);
        border.paintBorder(new JPanel(), g, 0, 0, SIZE, SIZE);
        g.dispose();
        return image;
    }
}
