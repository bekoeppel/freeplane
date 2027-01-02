package org.freeplane.view.swing.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;

import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.freeplane.core.resources.ResourceBundles;
import org.freeplane.core.resources.ResourceController;
import org.freeplane.core.ui.IMouseListener;
import org.freeplane.core.ui.IUserInputListenerFactory;
import org.freeplane.features.link.ConnectorArrows;
import org.freeplane.features.link.ConnectorModel;
import org.freeplane.features.link.ConnectorShape;
import org.freeplane.features.link.LinkController;
import org.freeplane.features.map.MapController;
import org.freeplane.features.map.MapModel;
import org.freeplane.features.map.NodeModel;
import org.freeplane.features.mode.Controller;
import org.freeplane.features.mode.ModeController;
import org.freeplane.features.text.TextController;
import org.freeplane.features.ui.IMapViewManager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class MapViewConnectorPaintingTest {
    private Controller previousController;
    private ResourceController resourceController;
    private ModeController modeController;
    private MapView uut;
    private NodeView source;
    private NodeView target;
    private ConnectorModel connector;
    private JViewport viewport;

    @Before
    public void setUp() throws Exception {
        previousController = Controller.getCurrentController();
        Controller controller = mock(Controller.class);
        resourceController = mock(ResourceController.class);
        ResourceBundles bundles = mock(ResourceBundles.class);
        when(resourceController.getResources()).thenReturn(bundles);
        when(bundles.getResourceString(anyString())).thenAnswer(call -> call.getArgument(0));
        IMapViewManager mapViewManager = mock(IMapViewManager.class);
        modeController = mock(ModeController.class);
        MapController mapController = mock(MapController.class);
        IUserInputListenerFactory userInputListenerFactory = mock(IUserInputListenerFactory.class);
        IMouseListener mapMouseListener = mock(IMouseListener.class);
        TextController textController = mock(TextController.class);

        when(controller.getResourceController()).thenReturn(resourceController);
        when(controller.getMapViewManager()).thenReturn(mapViewManager);
        when(controller.getModeController()).thenReturn(modeController);
        when(modeController.getMapController()).thenReturn(mapController);
        when(modeController.getUserInputListenerFactory()).thenReturn(userInputListenerFactory);
        when(modeController.getExtension(TextController.class)).thenReturn(textController);
        when(userInputListenerFactory.getMapMouseListener()).thenReturn(mapMouseListener);
        when(userInputListenerFactory.getMapMouseWheelListener()).thenReturn(new MouseAdapter() {
        });
        when(resourceController.getProperty(anyString())).thenReturn("");
        when(resourceController.getIntProperty(anyString(), anyInt())).thenAnswer(invocation -> invocation.getArgument(1));
        when(resourceController.getColorProperty(anyString())).thenReturn(Color.BLACK);
        when(resourceController.getLengthProperty(anyString())).thenReturn(10);

        Controller.setCurrentController(controller);
        connectTwoRegisteredViews();
    }

    @After
    public void tearDown() {
        Controller.setCurrentController(previousController);
    }

    private void connectTwoRegisteredViews() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapModel map = new MapModel((sourceMap, targetMap, withChildren) -> null, null, null);
            map.setRoot(new NodeModel("root", map));
            NodeModel targetNode = new NodeModel("target", map);
            map.getRootNode().insert(targetNode);
            targetNode.setID("target");
            uut = new MapView(map, modeController) {
                @Override public void setMap(MapModel viewedMap) {}
            };
            viewport = new JViewport();
            viewport.setSize(220, 100);
            viewport.setView(uut);
            uut.setSize(1000, 100);
            source = endpoint(map.getRootNode(), 20);
            target = endpoint(targetNode, 180);
            uut.attachRootViewForTest(source);
            source.add(target, 0);

            connector = new ConnectorModel(map.getRootNode(), targetNode.getID());
            connector.setStartInclination(new Point(40, 0));
            connector.setEndInclination(new Point(-40, 0));
            LinkController links = mock(LinkController.class);
            when(modeController.getExtension(LinkController.class)).thenReturn(links);
            when(links.hasNodeLinks(map, uut)).thenReturn(true);
            doReturn(Collections.singletonList(connector)).when(links).getLinksFrom(map.getRootNode(), uut);
            when(links.getShape(connector)).thenReturn(ConnectorShape.LINE);
            when(links.getColor(connector)).thenReturn(Color.BLUE);
            when(links.getOpacity(connector)).thenReturn(255);
            when(links.getWidth(connector)).thenReturn(1);
            ConnectorArrows arrows = ConnectorArrows.NONE;
            when(links.getArrows(connector)).thenReturn(arrows);
        });
        setField(uut, "showConnectors", "true");
    }

    private NodeView endpoint(NodeModel node, int x) {
        NodeView view = new TestNodeView(node, uut) {
            @Override
            public Point getLinkPoint(Point inclination) {
                return new Point(x, 40);
            }

            @Override
            public boolean isTopOrLeft() {
                return false;
            }

            @Override
            public int getZoomedFoldingMarkHalfSize() {
                return 3;
            }
        };
        MainView main = view.getMainView();
        main.setPainter(new ForkPainter(main));
        main.setBounds(x, 40, 10, 10);
        node.addViewer(view);
        return view;
    }

    @Test
    public void paintsConnectorBetweenAttachedEndpoints() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage image = paint();

            assertThat(image.getRGB(100, 40)).isEqualTo(Color.BLUE.getRGB());
            assertThat(uut.detectObject(new Point(100, 40))).isSameAs(connector);
        });
    }

    @Test
    public void treatsDetachedEndpointAsAbsent() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            source.remove(target);
            assertThat(uut.getNodeView(target.getNode())).isSameAs(target);

            assertOnlySourceEndIsPainted(paint());
        });
    }

    @Test
    public void hidesSingleEndedConnectorWhenConfigured() throws Exception {
        setField(uut, "hideSingleEndConnectors", true);
        SwingUtilities.invokeAndWait(() -> {
            source.remove(target);

            BufferedImage image = paint();

            assertThat(image.getRGB(40, 40)).isZero();
            assertThat(uut.detectObject(new Point(40, 40))).isNull();
        });
    }

    @Test
    public void hiddenStubDoesNotSuppressTheNextConnector() throws Exception {
        setField(uut, "hideSingleEndConnectors", true);
        SwingUtilities.invokeAndWait(() -> {
            NodeModel root = source.getNode();
            NodeModel hidden = new NodeModel("hidden", uut.getMap());
            root.insert(hidden);
            hidden.setID("hidden");
            ConnectorModel stub = new ConnectorModel(root, hidden.getID());
            LinkController links = modeController.getExtension(LinkController.class);
            doReturn(Arrays.asList(stub, connector)).when(links).getLinksFrom(root, uut);

            assertThat(paint().getRGB(100, 40)).isEqualTo(Color.BLUE.getRGB());
            assertThat(uut.detectObject(new Point(100, 40))).isSameAs(connector);
        });
    }

    @Test
    public void skipsConnectorWithoutAttachedEndpoints() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            uut.remove(source);
            uut.attachRootViewForTest(new TestNodeView(source.getNode(), uut));
            assertThat(uut.getNodeView(source.getNode())).isSameAs(source);

            BufferedImage image = paint();

            assertThat(image.getRGB(40, 40)).isZero();
            assertThat(image.getRGB(160, 40)).isZero();
            assertThat(uut.detectObject(new Point(100, 40))).isNull();
        });
    }

    @Test
    public void ignoresDetachedEndpointsWhenPrinting() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            source.remove(target);
            target.getMainView().setLocation(730, 40);
            viewport.setViewPosition(new Point(700, 0));
            assertThat(viewport.getViewRect().contains(target.getMainView().getBounds())).isTrue();
            assertThat(paint().getRGB(40, 40)).isZero();
            when(resourceController.getProperty("fit_map")).thenReturn("PAGE");

            uut.preparePrinting();
            try {
                assertOnlySourceEndIsPainted(paint());
            } finally {
                uut.endPrinting();
            }
        });
    }

    private void assertOnlySourceEndIsPainted(BufferedImage image) {
        assertThat(image.getRGB(40, 40)).isEqualTo(Color.BLUE.getRGB());
        assertThat(image.getRGB(100, 40)).isZero();
        assertThat(uut.detectObject(new Point(40, 40))).isSameAs(connector);
        assertThat(uut.detectObject(new Point(100, 40))).isNull();
    }

    private BufferedImage paint() {
        BufferedImage image = new BufferedImage(220, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setClip(0, 0, image.getWidth(), image.getHeight());
            uut.paintChildren(graphics);
            return image;
        } finally {
            graphics.dispose();
        }
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = MapView.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class TestNodeView extends NodeView {
        private TestNodeView(NodeModel viewedNode, MapView map) {
            super(viewedNode, map);
            setMainView(new MainView());
        }

        @Override
        public boolean isContentVisible() {
            return true;
        }

        @Override
        void updateIcons() {
        }

        @Override
        void fireFoldingChanged() {
        }

        @Override
        void resetLayoutPropertiesRecursively() {
        }
    }
}
