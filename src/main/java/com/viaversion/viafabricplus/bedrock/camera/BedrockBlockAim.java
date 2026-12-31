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

import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemMetadata;
import com.viaversion.viafabricplus.bedrock.block.BedrockCustomBlocks;
import com.viaversion.viafabricplus.injection.access.core.IConnection;
import com.viaversion.viaversion.api.connection.UserConnection;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.LiquidBlock;
import net.pistonmaster.stackanvil.camera.CameraAimAssistBlocks;
import net.pistonmaster.stackanvil.camera.CameraAimAssistBlocks.Block;
import net.pistonmaster.stackanvil.camera.CameraAimAssistFrustum;
import net.pistonmaster.stackanvil.camera.CameraAimAssistTargeting;
import net.pistonmaster.stackanvil.camera.CameraPose.Vector;
import net.pistonmaster.stackanvil.camera.CameraRaycast.Box;
import net.raphimc.viabedrock.api.model.CameraAimAssistClientState;
import net.raphimc.viabedrock.api.model.CameraAimAssistFrame;
import net.raphimc.viabedrock.api.model.CameraAimAssistFrame.Angles;
import net.raphimc.viabedrock.api.model.CameraAimAssistPolicies;
import net.raphimc.viabedrock.protocol.model.CameraAimAssistRegistry.Settings;
import net.raphimc.viabedrock.protocol.model.Position3f;

import java.util.List;
import java.util.Objects;

/** Sample the translated world on the client thread. Only the selected point crosses to the packet thread. */
final class BedrockBlockAim {
    private final CameraAimAssistBlocks blocks = new CameraAimAssistBlocks();
    private CameraAimAssistFrustum frustum;
    private CameraAimAssistFrame frame;
    private Settings settings;
    private CameraAimAssistPolicies policies;
    private ClientLevel level;
    private int tick;
    private volatile Target target;

    private record Target(UserConnection user, Position3f point) { }

    Position3f target(final UserConnection user) {
        final Target selected = this.target;
        return selected != null && selected.user == user ? selected.point : null;
    }

    void invalidate(final CameraAimAssistClientState state) {
        if (this.frame != state.frame() || this.policies != state.policies() || state.view() == null || !Objects.equals(this.settings, state.view().active())) this.clear();
    }

    void clear() {
        if (this.frame != null) this.blocks.reset();
        this.frame = null;
        this.level = null;
        this.settings = null;
        this.policies = null;
        this.target = null;
        this.frustum = null;
        this.tick = 0;
    }

    void update(final CameraAimAssistClientState state, final LocalPlayer player, final ClientLevel level) {
        final var view = state.view();
        if (player == null || level == null || player.isRemoved() || view == null || state.frame() == null || view.active() == null || view.active().debug()
                || !(player.connection.getConnection() instanceof IConnection connection)) {
            this.clear();
            return;
        }
        if (this.frame != state.frame() || this.level != level || this.policies != state.policies() || !view.active().equals(this.settings)) {
            this.clear();
            this.frame = state.frame();
            this.level = level;
            this.settings = view.active();
            this.policies = state.policies();
        }
        final var held = state.heldItem();
        if ((++this.tick & 1) != 0) {
            this.frame.capture(this.tick, new PlayerInput(player, level));
            final var stack = player.getMainHandItem();
            final String identifier = BedrockItemMetadata.get(stack.get(DataComponents.CUSTOM_DATA)).identifier();
            final String item = stack.isEmpty() ? "" : identifier != null && !identifier.isEmpty() ? identifier : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            held.capture(this.tick, false, item, this.settings.preset(), this.policies, this.frame.sample().inLiquid());
            final var sample = this.frame.sample();
            this.frustum = CameraAimAssistFrustum.create(sample.eye(), sample.direction(), this.settings.angleX(), this.settings.angleY(), this.settings.distance());
        }
        final var world = new World(level, this.policies.select(this.settings.preset(), held.category()));
        final var point = this.capture(this.tick, this.frustum, this.settings.distanceMode(), held.targetLiquids(), world);
        if ((this.tick & 1) == 0) this.target = point == null ? null : new Target(connection.viaFabricPlus$getUserConnection(), point);
    }

    Position3f capture(final int tick, final CameraAimAssistFrustum frustum, final boolean distanceMode, final boolean liquids, final CameraAimAssistBlocks.World world) {
        this.blocks.capture(tick, frustum, liquids, world);
        if ((tick & 1) != 0) return null;
        final var targets = this.blocks.visibleTargets(frustum.origin(), frustum.distance(), liquids, world);
        final var selected = CameraAimAssistTargeting.select(frustum.origin(), frustum.direction(), distanceMode ? 1 : 0,
                targets.stream().map(CameraAimAssistBlocks.Target::candidate).toList());
        if (selected == null) return null;
        final Vector point = selected.position();
        return new Position3f(point.x(), point.y(), point.z());
    }

    private record PlayerInput(LocalPlayer player, ClientLevel level) implements CameraAimAssistFrame.Input {
        @Override
        public Vector position() {
            return new Vector((float) this.player.getX(), (float) this.player.getEyeY(), (float) this.player.getZ());
        }

        @Override
        public Vector eye(final Vector position) {
            return position;
        }

        @Override
        public CameraAimAssistFrame.Rotation rotation() {
            return new CameraAimAssistFrame.Rotation(new Angles(this.player.getXRot(), this.player.getYRot()),
                    new Angles(this.player.xRotO, this.player.yRotO));
        }

        @Override
        public boolean liquid(final int x, final int y, final int z) {
            return !this.level.getFluidState(new BlockPos(x, y, z)).isEmpty();
        }
    }

    private record World(ClientLevel level, CameraAimAssistPolicies.Selection policy) implements CameraAimAssistBlocks.World {
        @Override
        public Block base(final int x, final int y, final int z) {
            final var pos = new BlockPos(x, y, z);
            final var state = this.level.getBlockState(pos);
            if (state.isAir()) return null;
            if (state.getBlock() instanceof LiquidBlock) return this.liquid(pos);
            final var custom = BedrockCustomBlocks.current(state);
            if (custom != null) {
                final var definition = custom.definition();
                final var box = BedrockCameraWorld.envelope(definition.selectionBoxesAt(x, y, z));
                final String name = definition.bedrockState();
                final int properties = name.indexOf('[');
                return box == null ? null : this.policy.block(properties < 0 ? name : name.substring(0, properties), List.of(), box, false, 0);
            }
            final var shape = state.getShape(this.level, pos);
            if (shape.isEmpty()) return null;
            final var b = shape.bounds();
            final var bounds = new Box(x + (float) b.minX, y + (float) b.minY, z + (float) b.minZ, x + (float) b.maxX, y + (float) b.maxY, z + (float) b.maxZ);
            return this.policy.block(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), List.of(), bounds, false, 0);
        }

        @Override
        public Block extra(final int x, final int y, final int z) {
            final var pos = new BlockPos(x, y, z);
            return this.level.getBlockState(pos).getBlock() instanceof LiquidBlock ? null : this.liquid(pos);
        }

        private Block liquid(final BlockPos pos) {
            final var fluid = this.level.getFluidState(pos);
            if (fluid.isEmpty()) return null;
            final int x = pos.getX(), y = pos.getY(), z = pos.getZ();
            return this.policy.block(BuiltInRegistries.BLOCK.getKey(fluid.createLegacyBlock().getBlock()).toString(), List.of(),
                    new Box(x, y, z, x + 1, y + fluid.getHeight(this.level, pos), z + 1), true, fluid.isSource() ? 0 : 1);
        }
    }
}
