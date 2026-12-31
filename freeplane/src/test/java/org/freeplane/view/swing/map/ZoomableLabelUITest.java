package org.freeplane.view.swing.map;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;

import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicHTML;

import org.junit.Test;

public class ZoomableLabelUITest {
    @Test
    public void rebuildsHtmlOnlyWhenAttachingToADisplay() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ZoomableLabel label = new ZoomableLabel();
            label.setText("<html>First line<br>Second line</html>");
            Object renderer = label.getClientProperty(BasicHTML.propertyKey);
            assertNotNull(renderer);

            Graphics2D graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
            try {
                GraphicsConfiguration display = graphics.getDeviceConfiguration();
                label.getUI().propertyChange(new PropertyChangeEvent(label, "graphicsConfiguration", display, null));
                assertSame(renderer, label.getClientProperty(BasicHTML.propertyKey));

                label.getUI().propertyChange(new PropertyChangeEvent(label, "graphicsConfiguration", null, display));
                Object refreshed = label.getClientProperty(BasicHTML.propertyKey);
                assertNotNull(refreshed);
                assertNotSame(renderer, refreshed);
            } finally {
                graphics.dispose();
            }
        });
    }
}
