package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.raphimc.viabedrock.api.model.CustomBlockVisual;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockCustomBlocksTest {

    @Test
    void keepsSelectionWhenCollisionIsDisabledAndDoesNotOccludeCutoutGeometry() {
        final CustomBlockVisual definition = definition(List.of(), List.of(box(0.25, 0, 0.25, 0.75, 0.5, 0.75)), false);
        final var visual = BedrockCustomBlocks.visual(definition);

        assertTrue(visual.collision().isEmpty());
        assertFalse(visual.selection().isEmpty());
        assertEquals(0.25, visual.selection().min(Direction.Axis.X));
        assertEquals(0.5, visual.selection().max(Direction.Axis.Y));
        assertTrue(visual.occlusion().isEmpty());
        assertFalse(visual.fullCollision());
        assertFalse(visual.largeCollision());
    }

    @Test
    void retainsHolesAndRecognizesCollisionExtendingOutsideTheBlock() {
        final var visual = BedrockCustomBlocks.visual(definition(List.of(
            box(-0.25, 0, 0, 0.25, 1, 1), box(0.75, 0, 0, 1.25, 1, 1)), List.of(), false));

        assertTrue(visual.largeCollision());
        assertFalse(visual.fullCollision());
        assertFalse(Shapes.joinIsNotEmpty(visual.collision(), Shapes.box(0.3, 0.1, 0.1, 0.7, 0.9, 0.9), BooleanOp.AND));
        assertEquals(-0.25, visual.collision().min(Direction.Axis.X));
        assertEquals(1.25, visual.collision().max(Direction.Axis.X));
    }

    @Test
    void joinsFullBlockBoxesAndRejectsNonFiniteOrEmptyBounds() {
        final var visual = BedrockCustomBlocks.visual(definition(List.of(
            box(0, 0, 0, 0.5, 1, 1), box(0.5, 0, 0, 1, 1, 1),
            box(0, 0, 0, 0, 1, 1), box(Double.NaN, 0, 0, 1, 1, 1)), List.of(), true));

        assertTrue(visual.fullCollision());
        assertFalse(visual.largeCollision());
        assertTrue(Shapes.equal(Shapes.block(), visual.occlusion()));
        assertTrue(Shapes.equal(Shapes.block(), visual.collision()));
    }

    private static CustomBlockVisual definition(final List<CustomBlockVisual.Box> collision, final List<CustomBlockVisual.Box> selection, final boolean occluding) {
        return new CustomBlockVisual("test:block", 1, "test_texture", "{}", occluding ? "opaque" : "alpha_test", collision, selection, occluding, 0, 0, java.util.Map.of(), java.util.Map.of());
    }

    private static CustomBlockVisual.Box box(final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ) {
        return new CustomBlockVisual.Box(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
