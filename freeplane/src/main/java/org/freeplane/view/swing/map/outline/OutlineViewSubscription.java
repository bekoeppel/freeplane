package org.freeplane.view.swing.map.outline;

import java.awt.Component;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;

import javax.swing.SwingUtilities;

import org.freeplane.features.mode.Controller;
import org.freeplane.features.ui.IMapViewChangeListener;
import org.freeplane.features.ui.IMapViewManager;

/** Listen for changes only while the outline is on screen. */
final class OutlineViewSubscription implements HierarchyListener {
    private final IMapViewChangeListener listener;
    private final Runnable onHide;
    private IMapViewManager manager;

    OutlineViewSubscription(IMapViewChangeListener listener, Runnable onHide) {
        this.listener = listener;
        this.onHide = onHide;
    }

    @Override
    public void hierarchyChanged(HierarchyEvent event) {
        if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0)
            return;

        // Rebuilding the tree changes listeners. Let the visibility preference finish notifying them first.
        Component pane = event.getComponent();
        SwingUtilities.invokeLater(() -> update(pane));
    }

    private void update(Component pane) {
        if (pane.isShowing()) {
            if (manager == null) {
                manager = Controller.getCurrentController().getMapViewManager();
                manager.addMapViewChangeListener(listener);
            }
            Window window = SwingUtilities.getWindowAncestor(pane);
            Component view = manager.getLastSelectedMapViewContainedIn(window);
            if (view != null)
                listener.afterWindowLastSelectedMapViewChanged(window, view);
            else
                listener.afterWindowLastSelectedMapViewRemoved(window);
        } else if (manager != null) {
            manager.removeMapViewChangeListener(listener);
            manager = null;
            onHide.run();
        }
    }
}
