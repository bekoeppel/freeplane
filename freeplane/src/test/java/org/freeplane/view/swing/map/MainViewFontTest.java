package org.freeplane.view.swing.map;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.awt.Font;

import org.freeplane.core.resources.ResourceController;
import org.freeplane.core.ui.components.UITools;
import org.freeplane.features.mode.ModeController;
import org.freeplane.features.nodestyle.NodeStyleController;
import org.junit.Test;
import org.mockito.MockedStatic;

public class MainViewFontTest {
    @Test
    public void plainNodeUsesTheSameWholePixelSizeAsWrappedText() {
        try (MockedStatic<ResourceController> controllers = mockStatic(ResourceController.class)) {
            ResourceController resources = mock(ResourceController.class);
            when(resources.getProperty(anyString())).thenReturn("");
            controllers.when(ResourceController::getResourceController).thenReturn(resources);
            NodeView node = mock(NodeView.class);
            MapView map = mock(MapView.class);
            ModeController mode = mock(ModeController.class);
            NodeStyleController styles = mock(NodeStyleController.class);
            when(node.getMap()).thenReturn(map);
            when(map.getModeController()).thenReturn(mode);
            when(mode.getExtension(NodeStyleController.class)).thenReturn(styles);

            // Simulate 10 pt at 136 dpi regardless of the test machine's scale.
            float pixels = 10f * 136 / 72;
            Font font = new Font(Font.SANS_SERIF, Font.BOLD, 10).deriveFont(pixels / UITools.FONT_SCALE_FACTOR);
            when(styles.getFont(node.getNode(), node.getStyleOption())).thenReturn(font);
            MainView view = new MainView();
            view.updateFont(node);

            assertEquals(19f, view.getFont().getSize2D(), 0f);
            assertEquals(font.getStyle(), view.getFont().getStyle());
            assertEquals(font.getFamily(), view.getFont().getFamily());
        }
    }
}
