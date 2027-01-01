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

import com.viaversion.viaversion.api.connection.UserConnection;
import net.raphimc.viabedrock.api.model.CameraAimAssistFrame.Angles;
import net.raphimc.viabedrock.protocol.model.Position3f;
import net.pistonmaster.stackanvil.camera.CameraAimAssistBlocks;
import net.pistonmaster.stackanvil.camera.CameraAimAssistBlocks.Block;
import net.pistonmaster.stackanvil.camera.CameraAimAssistFrustum;
import net.pistonmaster.stackanvil.camera.CameraPose.Vector;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.raphimc.viabedrock.api.model.CameraAimAssistMessage.Binding;
import net.raphimc.viabedrock.api.model.CameraAimAssistPolicies;
import net.raphimc.viabedrock.protocol.model.CameraAimAssistRegistry.ActorKey;
import net.raphimc.viabedrock.protocol.model.CameraAimAssistData;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.pistonmaster.stackanvil.camera.CameraRaycast.Box;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class BedrockAimSelectionTest {
    @Test
    void onlyMatchingDetachedControlsTurnThePlayerTowardTheSelectedPoint() {
        final var user = mock(UserConnection.class);
        final var target = new BedrockAimSelection.Target(user, new Position3f(7, 8, 9), null, null, null);
        final var origin = new Vector(4, 5, 9);
        final var current = new Angles(0, 25);
        final var turn = target.steering(user, "minecraft:follow_orbit", 1, origin, current);
        assertEquals(-45F, turn.pitch(), .0001F);
        assertEquals(-90F, turn.yaw(), .0001F);
        assertNull(target.steering(user, "minecraft:follow_orbit", 2, origin, current));
        assertNull(target.steering(user, "minecraft:first_person", 1, origin, current));
        assertNull(target.steering(mock(UserConnection.class), "minecraft:free", 1, origin, current));
    }


    @Test
    void presetRescanKeepsTheActorOnlyWhileItsOriginalBindingIsLive() {
        final var cow = new BedrockActorAim.Actor(8, UUID.randomUUID(), UUID.randomUUID());
        final var target = new BedrockAimSelection.Target(null, new Position3f(1, 2, 3), cow, null, null);
        final var floor = new Floor();
        try (var camera = mockStatic(BedrockCameraAimAssist.class)) {
            camera.when(() -> BedrockCameraAimAssist.binding(cow.uuid())).thenReturn(
                    new Binding(1, cow.uuid(), cow.lifetime(), 8, 0, 0, 1, false),
                    new Binding(2, cow.uuid(), UUID.randomUUID(), 8, 0, 0, 1, false),
                    null);
            assertTrue(target.remainsSelectable(floor));
            assertFalse(target.remainsSelectable(floor));
            assertFalse(target.remainsSelectable(floor));
        }
    }

    @Test
    void switchingBackToAnAllowedPresetKeepsTheHeldItemsActorExclusionUntilRemoval() {
        final var local = new Binding(1, UUID.randomUUID(), UUID.randomUUID(), 1, 0, 1, -1, true);
        final var priorities = Map.of(new ActorKey(0, 1, 0), 30, new ActorKey(0, 1, 1), 30,
                new ActorKey(1, 0, 0), -2, new ActorKey(1, 1, 1), 30);
        assertEquals(0, BedrockActorAim.priority(priorities, local, 1, 0));
        assertEquals(30, BedrockActorAim.priority(priorities, local, 1, 1));
        assertEquals(30, BedrockActorAim.priority(priorities, local, 0, 0));
    }
    @Test
    void angleAndDistanceChooseDifferentFloorCellsAndRemovalReleasesTheTarget() {
        final var aim = new BedrockAimSelection();
        final var frustum = CameraAimAssistFrustum.create(new Vector(.5F, 111.62001F, .5F),
                new Vector(0, -.1391731F, .9902681F), 60, 40, 6);
        final var floor = new Floor();
        assertNull(aim.capture(1, frustum, false, floor));
        final var angle = new BedrockAimSelection.Completed(null, frustum, aim.capture(2, frustum, false, floor), List.of());
        assertEquals(new Vec3(.5, 110, 4.5), angle.select(false).block().getLocation());
        assertTrue(angle.select(false).remainsSelectable(floor));
        aim.capture(3, frustum, false, floor);
        final var distance = new BedrockAimSelection.Completed(null, frustum, aim.capture(4, frustum, false, floor), List.of());
        assertEquals(new Vec3(.5, 110, 2.5), distance.select(true).block().getLocation());
        floor.excluded = true;
        assertFalse(distance.select(true).remainsSelectable(floor));
        floor.excluded = false;
        floor.removed = true;
        assertFalse(distance.select(true).remainsSelectable(floor));
        aim.capture(5, frustum, false, floor);
        assertNull(new BedrockAimSelection.Completed(null, frustum, aim.capture(6, frustum, false, floor), List.of()).select(true));
    }

    @Test
    void switchingModeMovesTheHitFromCowToFloorWhileTheNextScanIsIncomplete() {
        final var aim = new BedrockAimSelection();
        final var frustum = CameraAimAssistFrustum.create(new Vector(.5F, 111.62001F, .5F),
                new Vector(0, -.1391731F, .9902681F), 60, 40, 6);
        final var cow = new BedrockActorAim.Actor(8, UUID.randomUUID(), UUID.randomUUID());
        final var candidates = frustum.candidates(cow, List.of(), List.of(),
                new Box(.05F, 110, 2.65F, .95F, 111.3F, 3.55F), 0, .8F);
        final var floor = new Floor();
        aim.capture(1, frustum, false, floor);
        final var hits = new BedrockAimSelection.Completed(null, frustum, aim.capture(2, frustum, false, floor), candidates);
        final var actor = hits.select(false);
        assertEquals(cow, actor.actor());
        assertEquals(110.65F, actor.point().y(), .00001F);

        aim.capture(3, frustum, false, floor);
        try (var camera = mockStatic(BedrockCameraAimAssist.class)) {
            camera.when(() -> BedrockCameraAimAssist.binding(cow.uuid())).thenReturn(
                    new Binding(1, cow.uuid(), cow.lifetime(), 8, 0, 0, 1, false));
            assertEquals(cow, hits.reselect(false).actor());
            camera.when(() -> BedrockCameraAimAssist.binding(cow.uuid())).thenReturn(null);
            assertEquals(new BlockPos(0, 109, 4), hits.reselect(false).block().getBlockPos());
        }
        final var block = hits.select(true);
        assertEquals(new BlockPos(0, 109, 2), block.block().getBlockPos());
        assertEquals(Direction.UP, block.block().getDirection());
    }

    @Test
    void stoneExclusionOverridesItsExplicitPriorityAndLeavesOtherPickaxeTargetsSelectable() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var level = mock(ClientLevel.class);
        when(level.getBlockState(new BlockPos(0, 0, 0))).thenReturn(Blocks.STONE.defaultBlockState());
        when(level.getBlockState(new BlockPos(0, 0, 1))).thenReturn(Blocks.IRON_BLOCK.defaultBlockState());
        final var category = new CameraAimAssistData.Category("local:targets", List.of(),
                List.of(new CameraAimAssistData.Priority("minecraft:stone", 60)),
                List.of(new CameraAimAssistData.Priority("minecraft:is_pickaxe_item_destructible", 45)), List.of(), 30, 30);
        final var preset = new CameraAimAssistData.Preset("local:tags", List.of(), List.of(), List.of("stone"),
                List.of(), List.of(), List.of(), category.name(), category.name());
        final var policies = new CameraAimAssistPolicies(new CameraAimAssistData.Definitions(List.of(category), List.of(preset), 0));
        final var world = new BedrockAimSelection.World(level, policies.select(preset.name(), category.name()));
        assertTrue(world.base(0, 0, 0).excluded());
        final var iron = world.base(0, 0, 1);
        assertFalse(iron.excluded());
        assertEquals(45, iron.priority());
    }

    @Test
    void bucketTargetsTheTopOfTheWaterCellAndEmptyHandIgnoresIt() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var level = mock(ClientLevel.class);
        final var water = new BlockPos(0, 109, 4);
        when(level.getBlockState(any(BlockPos.class))).thenAnswer(call ->
                (water.equals(call.getArgument(0)) ? Blocks.WATER : Blocks.AIR).defaultBlockState());
        when(level.getFluidState(any(BlockPos.class))).thenAnswer(call ->
                level.getBlockState(call.getArgument(0)).getFluidState());
        final var bucket = new CameraAimAssistData.Category("minecraft:bucket", List.of(),
                List.of(new CameraAimAssistData.Priority("minecraft:water", 60)), List.of(), List.of(), 30, 30);
        final var policies = new CameraAimAssistPolicies(new CameraAimAssistData.Definitions(List.of(bucket), List.of(), 0));
        final var world = new BedrockAimSelection.World(level, policies.select("", bucket.name()));
        final var frustum = CameraAimAssistFrustum.create(new Vector(.5F, 111.62001F, .5F),
                new Vector(0, -.1391731F, .9902681F), 60, 40, 6);
        final var aim = new BedrockAimSelection();
        aim.capture(1, frustum, true, world);
        final var hit = new BedrockAimSelection.Completed(null, frustum, aim.capture(2, frustum, true, world), List.of()).select(false);
        assertEquals(water, hit.block().getBlockPos());
        assertEquals(110F, hit.point().y());
        aim.capture(3, frustum, false, world);
        assertNull(new BedrockAimSelection.Completed(null, frustum, aim.capture(4, frustum, false, world), List.of()).select(false));
    }

    private static final class Floor implements CameraAimAssistBlocks.World {
        boolean removed;
        boolean excluded;

        @Override
        public Block base(final int x, final int y, final int z) {
            if (this.removed || y != 109) return null;
            return new Block(new Box(x, y, z, x + 1, y + 1, z + 1), false, 30, this.excluded, 0);
        }

        @Override
        public Block extra(final int x, final int y, final int z) {
            return null;
        }
    }
}
