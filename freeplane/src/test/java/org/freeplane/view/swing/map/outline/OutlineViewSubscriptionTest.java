package org.freeplane.view.swing.map.outline;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.freeplane.features.mode.Controller;
import org.freeplane.features.ui.IMapViewChangeListener;
import org.freeplane.features.ui.IMapViewManager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class OutlineViewSubscriptionTest {
    private final IMapViewManager manager = mock(IMapViewManager.class);
    private final IMapViewChangeListener listener = mock(IMapViewChangeListener.class);
    private final Runnable detach = mock(Runnable.class);
    private final OutlineViewSubscription subscription = new OutlineViewSubscription(listener, detach);
    private final JPanel pane = new JPanel();
    private Controller previous;

    @Before
    public void setUp() throws Exception {
        previous = Controller.getCurrentController();
        Controller controller = mock(Controller.class);
        when(controller.getMapViewManager()).thenReturn(manager);
        Controller.setCurrentController(controller);
        SwingUtilities.invokeAndWait(() -> {
            pane.setVisible(false);
            pane.addHierarchyListener(subscription);
            pane.addNotify();
        });
    }

    @After
    public void tearDown() throws Exception {
        SwingUtilities.invokeAndWait(pane::removeNotify);
        SwingUtilities.invokeAndWait(() -> Controller.setCurrentController(previous));
    }

    @Test
    public void hiddenOutlineDoesNotSubscribeAndReopeningUsesTheLatestSelection() throws Exception {
        changeVisibility(false);
        verifyNoInteractions(manager, listener, detach);

        JPanel first = new JPanel();
        JPanel second = new JPanel();
        when(manager.getLastSelectedMapViewContainedIn(null)).thenReturn(first, second);
        changeVisibility(true);
        verify(manager).addMapViewChangeListener(listener);
        verify(listener).afterWindowLastSelectedMapViewChanged(null, first);

        changeVisibility(false);
        verify(manager).removeMapViewChangeListener(listener);
        verify(detach).run();

        changeVisibility(true);
        verify(listener).afterWindowLastSelectedMapViewChanged(null, second);
        verify(listener, never()).afterWindowLastSelectedMapViewRemoved(null);
    }

    @Test
    public void ignoresShowFollowedByHideBeforeTheQueuedUpdate() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            pane.setVisible(true);
            pane.setVisible(false);
        });
        SwingUtilities.invokeAndWait(() -> {});
        verifyNoInteractions(manager, listener, detach);
    }

    private void changeVisibility(boolean showing) throws Exception {
        SwingUtilities.invokeAndWait(() -> pane.setVisible(showing));
        SwingUtilities.invokeAndWait(() -> {});
    }
}
