package org.freeplane.view.swing.map;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.image.VolatileImage;
import java.util.function.Consumer;

import javax.swing.JComponent;
import javax.swing.JViewport;

/** Map pixels retained for a single background drag. All bounds are in map coordinates. */
final class PanImage {
    private static final int MARGIN = 192;
    private static final long MAX_PIXELS = 20L * 1024 * 1024;

    private VolatileImage image;
    private GraphicsConfiguration device;
    private Dimension mapSize;
    private Rectangle bounds;
    private int scale;
    private float zoom;
    private Area exposed;

    boolean paint(JComponent view, float currentZoom, Graphics2D screen, Consumer<Graphics2D> painter) {
        if (exposed != null || !view.isOpaque() || !(view.getParent() instanceof JViewport))
            return false;
        GraphicsConfiguration configuration = view.getGraphicsConfiguration();
        AffineTransform transform = screen.getTransform();
        int pixelScale = (int) transform.getScaleX();
        if (configuration == null || pixelScale < 1 || transform.getScaleX() != pixelScale
                || transform.getScaleY() != pixelScale || transform.getShearX() != 0 || transform.getShearY() != 0)
            return false;

        Dimension size = view.getSize();
        Rectangle visible = ((JViewport) view.getParent()).getViewRect().intersection(new Rectangle(size));
        if (visible.isEmpty())
            return false;

        if (image != null && (scale != pixelScale || currentZoom != zoom || !size.equals(mapSize)
                || device != configuration || image.validate(configuration) != VolatileImage.IMAGE_OK))
            clear();

        if (bounds == null || !bounds.contains(visible)) {
            int width = Math.min(size.width, visible.width + 2 * MARGIN);
            int height = Math.min(size.height, visible.height + 2 * MARGIN);
            if ((long) width * height * pixelScale * pixelScale > MAX_PIXELS)
                return false;
            int x = Math.max(0, Math.min(visible.x - MARGIN, size.width - width));
            int y = Math.max(0, Math.min(visible.y - MARGIN, size.height - height));
            if (image == null || bounds == null || bounds.width != width || bounds.height != height) {
                clear();
                scale = pixelScale;
                zoom = currentZoom;
                mapSize = size;
                device = configuration;
                image = device.createCompatibleVolatileImage(width * scale, height * scale);
                image.validate(device);
            }
            update(new Rectangle(x, y, width, height), screen, painter);
        }

        if (image == null || image.contentsLost()) {
            clear();
            return false;
        }
        if (!screen.drawImage(image, bounds.x, bounds.y, bounds.width, bounds.height, null)
                || image.contentsLost()) {
            clear();
            return false;
        }
        return true;
    }

    private void update(Rectangle next, Graphics2D screen, Consumer<Graphics2D> painter) {
        Graphics2D buffer = image.createGraphics();
        try {
            exposed = new Area(next);
            if (bounds != null) {
                // A diagonal move exposes two strips. Paint their union in one traversal.
                Rectangle keep = next.intersection(bounds);
                if (!keep.isEmpty()) {
                    buffer.copyArea((keep.x - bounds.x) * scale, (keep.y - bounds.y) * scale,
                            keep.width * scale, keep.height * scale,
                            (bounds.x - next.x) * scale, (bounds.y - next.y) * scale);
                    exposed.subtract(new Area(keep));
                }
            }
            buffer.setRenderingHints(screen.getRenderingHints());
            buffer.setFont(screen.getFont());
            buffer.setColor(screen.getColor());
            buffer.scale(scale, scale);
            buffer.translate(-next.x, -next.y);
            buffer.setClip(exposed);
            painter.accept(buffer);
            bounds = next;
        } finally {
            exposed = null;
            buffer.dispose();
        }
    }

    boolean needsStub(Point start, Point end, int padding) {
        return exposed == null || exposed.intersects(
                Math.min(start.x, end.x) - padding, Math.min(start.y, end.y) - padding,
                Math.abs(start.x - end.x) + 2 * padding, Math.abs(start.y - end.y) + 2 * padding);
    }

    void clear() {
        if (image != null)
            image.flush();
        image = null;
        bounds = null;
    }
}
