package org.freeplane.view.swing.ui;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseEvent;

import org.freeplane.core.resources.ResourceController;
import org.freeplane.view.swing.map.MapView;
import org.freeplane.view.swing.ui.mindmapmode.MMapMouseListener;
import org.junit.Test;
import org.mockito.MockedStatic;

public class DefaultMapMouseListenerTest {
    @Test
    public void firstDragPansMapWhenPressPrecedesWindowFocus() {
        MapView map = mockMapView();
        Window window = mock(Window.class);
        when(map.getParent()).thenReturn(window);
        when(map.isValid()).thenReturn(true);
        when(map.getVisibleRect()).thenReturn(new Rectangle(0, 0, 200, 200));
        MMapMouseListener listener = new MMapMouseListener();

        listener.mousePressed(new MouseEvent(map, MouseEvent.MOUSE_PRESSED, 1, MouseEvent.BUTTON1_DOWN_MASK,
                50, 60, 50, 60, 1, false, MouseEvent.BUTTON1));
        when(window.isFocused()).thenReturn(true);
        listener.mouseDragged(new MouseEvent(map, MouseEvent.MOUSE_DRAGGED, 2, MouseEvent.BUTTON1_DOWN_MASK,
                60, 40, 60, 40, 0, false, MouseEvent.NOBUTTON));

        verify(map).scrollBy(-10, 20);
    }

    private MapView mockMapView() {
        // MapView reads preferences during class initialization.
        try (MockedStatic<ResourceController> controllers = mockStatic(ResourceController.class)) {
            ResourceController resources = mock(ResourceController.class);
            when(resources.getProperty(anyString())).thenReturn("");
            controllers.when(ResourceController::getResourceController).thenReturn(resources);
            return mock(MapView.class);
        }
    }
}
