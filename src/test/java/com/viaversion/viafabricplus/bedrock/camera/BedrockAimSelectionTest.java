/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.camera;

import net.pistonmaster.stackanvil.camera.CameraAimAssistBlocks;
import net.pistonmaster.stackanvil.camera.CameraAimAssistBlocks.Block;
import net.pistonmaster.stackanvil.camera.CameraAimAssistFrustum;
import net.pistonmaster.stackanvil.camera.CameraPose.Vector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.pistonmaster.stackanvil.camera.CameraRaycast.Box;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BedrockAimSelectionTest {
    @Test
    void angleAndDistanceChooseDifferentFloorCellsAndRemovalReleasesTheTarget() {
        final var aim = new BedrockAimSelection();
        final var frustum = CameraAimAssistFrustum.create(new Vector(.5F, 111.62001F, .5F),
                new Vector(0, -.1391731F, .9902681F), 60, 40, 6);
        final var floor = new Floor();
        assertNull(aim.capture(1, frustum, false, false, floor));
        assertEquals(new Vector(.5F, 110, 4.5F), aim.capture(2, frustum, false, false, floor).position());
        aim.capture(3, frustum, true, false, floor);
        assertEquals(new Vector(.5F, 110, 2.5F), aim.capture(4, frustum, true, false, floor).position());
        floor.removed = true;
        aim.capture(5, frustum, true, false, floor);
        assertNull(aim.capture(6, frustum, true, false, floor));
    }

    @Test
    void switchingFromAngleToDistanceMovesTheHitFromTheCowToTheFloor() {
        final var aim = new BedrockAimSelection();
        final var frustum = CameraAimAssistFrustum.create(new Vector(.5F, 111.62001F, .5F),
                new Vector(0, -.1391731F, .9902681F), 60, 40, 6);
        final var cow = new BedrockActorAim.Actor(8, UUID.randomUUID(), UUID.randomUUID());
        final var candidates = frustum.candidates(cow, List.of(), List.of(),
                new Box(.05F, 110, 2.65F, .95F, 111.3F, 3.55F), 0, .8F);
        final var floor = new Floor();
        aim.capture(1, frustum, false, false, floor);
        final var angle = aim.capture(2, frustum, false, false, floor);
        final var actor = BedrockAimSelection.select(null, frustum, false, angle, candidates);
        assertEquals(cow, actor.actor());
        assertEquals(110.65F, actor.point().y(), .00001F);

        aim.capture(3, frustum, true, false, floor);
        final var distance = aim.capture(4, frustum, true, false, floor);
        final var block = BedrockAimSelection.select(null, frustum, true, distance, candidates);
        assertEquals(new BlockPos(0, 109, 2), block.block().getBlockPos());
        assertEquals(Direction.UP, block.block().getDirection());
    }

    private static final class Floor implements CameraAimAssistBlocks.World {
        boolean removed;

        @Override
        public Block base(final int x, final int y, final int z) {
            if (this.removed || y != 109) return null;
            return new Block(new Box(x, y, z, x + 1, y + 1, z + 1), false, 30, false, 0);
        }

        @Override
        public Block extra(final int x, final int y, final int z) {
            return null;
        }
    }
}
