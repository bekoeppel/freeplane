package org.freeplane.view.swing.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.Test;

public class PanImageTest {
    @Test
    public void reusesPixelsAndPaintsBothExposedStripsOnDiagonalMoves() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try (Scene scene = new Scene()) {
                scene.move(400, 400, g -> fill(g, Color.RED));
                scene.move(420, 420, g -> fail("Small movement should reuse the entire image"));
                scene.assertPixel(0, 0, Color.RED);

                scene.move(650, 650, g -> {
                    assertFalse(scene.cache.needsStub(new Point(660, 660), new Point(700, 700), 10));
                    assertTrue(scene.cache.needsStub(new Point(660, 660), new Point(820, 660), 10));
                    assertTrue(scene.cache.needsStub(new Point(660, 660), new Point(660, 820), 10));
                    fill(g, Color.BLUE);
                });
                scene.assertPixel(10, 10, Color.RED);
                scene.assertPixel(190, 10, Color.BLUE);
                scene.assertPixel(10, 190, Color.BLUE);
                scene.assertPixel(190, 190, Color.BLUE);

                scene.move(400, 400, g -> fill(g, Color.GREEN));
                scene.assertPixel(10, 10, Color.GREEN);
                scene.assertPixel(190, 190, Color.RED);
            }
        });
    }

    @Test
    public void repaintsAfterZoomOrDiscardAndRestoresUnclippedConnectorPainting() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try (Scene scene = new Scene()) {
                scene.move(400, 400, g -> fill(g, Color.RED));
                scene.zoom = 2;
                scene.move(400, 400, g -> fill(g, Color.BLUE));
                scene.assertPixel(10, 10, Color.BLUE);
                scene.cache.clear();
                assertTrue(scene.cache.needsStub(new Point(), new Point(10, 10), 5));
                scene.move(400, 400, g -> fill(g, Color.GREEN));
                scene.assertPixel(10, 10, Color.GREEN);
            }
        });
    }

    @Test
    public void fallsBackToNormalPaintingForTransparencyOrFractionalScaling() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try (Scene scene = new Scene()) {
                Consumer<Graphics2D> unexpected = g -> fail("Should skip the pan image");
                scene.view.setOpaque(false);
                assertFalse(scene.cache.paint(scene.view, 1, scene.graphics, unexpected));
                scene.view.setOpaque(true);
                scene.graphics.scale(1.5, 1.5);
                assertFalse(scene.cache.paint(scene.view, 1, scene.graphics, unexpected));
            }
        });
    }

    private static void fill(Graphics2D graphics, Color color) {
        graphics.setColor(color);
        graphics.fillRect(0, 0, 2000, 2000);
    }

    private static class Scene implements AutoCloseable {
        final PanImage cache = new PanImage();
        final BufferedImage screen = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        final Graphics2D graphics = screen.createGraphics();
        final JViewport viewport = new JViewport();
        final JPanel view = new JPanel() {
            @Override
            public GraphicsConfiguration getGraphicsConfiguration() {
                return graphics.getDeviceConfiguration();
            }
        };
        float zoom = 1;

        Scene() {
            viewport.setSize(200, 200);
            viewport.setView(view);
            view.setSize(2000, 2000);
            view.setOpaque(true);
        }

        void move(int x, int y, Consumer<Graphics2D> painter) {
            viewport.setViewPosition(new Point(x, y));
            graphics.translate(-x, -y);
            assertTrue(cache.paint(view, zoom, graphics, painter));
            graphics.translate(x, y);
        }

        void assertPixel(int x, int y, Color color) {
            assertEquals(color.getRGB(), screen.getRGB(x, y));
        }

        @Override
        public void close() {
            cache.clear();
            graphics.dispose();
        }
    }
}
