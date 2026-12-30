package org.freeplane.view.swing.map;

import static org.freeplane.view.swing.map.MainView.DragOverDirection.*;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.awt.Point;
import java.awt.dnd.DropTargetDropEvent;

import org.freeplane.api.ChildrenSides;
import org.freeplane.api.LayoutOrientation;
import org.freeplane.core.resources.ResourceController;
import org.freeplane.features.map.NodeModel.Side;
import org.freeplane.view.swing.map.MainView.DragOverRelation;
import org.junit.Test;
import org.mockito.MockedStatic;

public class BranchDropTest {
    @Test
    public void leftBranchAcceptsChildrenOnTheLeftAndSiblingsOnTheRight() {
        assertEquals(DROP_LEFT, branchDrop(0, 100, true));
        assertEquals(DROP_LEFT, branchDrop(49, 100, true));
        assertEquals(DROP_UP, branchDrop(50, 100, true));
        assertEquals(DROP_UP, branchDrop(99, 100, true));
    }

    @Test
    public void rightBranchAcceptsChildrenOnTheRightAndSiblingsOnTheLeft() {
        assertEquals(DROP_UP, branchDrop(0, 100, false));
        assertEquals(DROP_UP, branchDrop(49, 100, false));
        assertEquals(DROP_RIGHT, branchDrop(50, 100, false));
        assertEquals(DROP_RIGHT, branchDrop(99, 100, false));
    }

    @Test
    public void droppingNearTheBottomNeverInsertsAfterTheTarget() {
        try (MockedStatic<ResourceController> controllers = mockStatic(ResourceController.class)) {
            ResourceController resources = mock(ResourceController.class);
            controllers.when(ResourceController::getResourceController).thenReturn(resources);
            NodeView node = mock(NodeView.class);
            when(node.childrenSides()).thenReturn(ChildrenSides.BOTH_SIDES);
            when(node.side()).thenReturn(Side.BOTTOM_OR_RIGHT);
            MainView view = new MainView() {
                @Override public NodeView getNodeView() { return node; }
                @Override public int getWidth() { return 100; }
                @Override public int getHeight() { return 30; }
            };
            DropTargetDropEvent drop = mock(DropTargetDropEvent.class);
            when(node.layoutOrientation()).thenReturn(LayoutOrientation.TOP_TO_BOTTOM);
            when(drop.getLocation()).thenReturn(new Point(49, 29));
            assertEquals(DragOverRelation.SIBLING_BEFORE, view.dragOverRelation(drop));
            when(node.isRoot()).thenReturn(true);
            assertEquals(DragOverRelation.NOT_AVAILABLE, view.dragOverRelation(drop));
            when(drop.getLocation()).thenReturn(new Point(50, 29));
            assertEquals(DragOverRelation.CHILD_AFTER, view.dragOverRelation(drop));

            // In a rotated layout DROP_RIGHT would normally insert a sibling after.
            when(node.isRoot()).thenReturn(false);
            when(node.layoutOrientation()).thenReturn(LayoutOrientation.LEFT_TO_RIGHT);
            assertEquals(DragOverRelation.NOT_AVAILABLE, view.dragOverRelation(drop));
        }
    }
}
