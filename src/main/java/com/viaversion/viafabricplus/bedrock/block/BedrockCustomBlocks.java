/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.connection.UserConnection;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.raphimc.viabedrock.api.model.CustomBlockVisual;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Session-specific shapes for block states reserved by the resource-pack converter. */
public final class BedrockCustomBlocks {

    private static volatile Snapshot snapshot = new Snapshot(null, Map.of(), Map.of());

    private BedrockCustomBlocks() {
    }

    public static @Nullable Visual current(final BlockState state) {
        if (Minecraft.getInstance() == null || Minecraft.getInstance().getConnection() == null) {
            return null;
        }
        final UserConnection connection = ViaFabricPlus.api().userConnection();
        final ResourcePackStorage storage = connection != null ? connection.get(ResourcePackStorage.class) : null;
        final Map<Integer, CustomBlockVisual> definitions = storage != null ? storage.getCustomBlockVisuals() : Map.of();
        Snapshot current = snapshot;
        if (current.connection() != connection || current.definitions() != definitions) {
            current = createSnapshot(connection, definitions);
        }
        return current.visuals().isEmpty() ? null : current.visuals().get(Block.getId(state));
    }

    private static synchronized Snapshot createSnapshot(final UserConnection connection, final Map<Integer, CustomBlockVisual> definitions) {
        final Snapshot current = snapshot;
        if (current.connection() == connection && current.definitions() == definitions) {
            return current;
        }
        final Map<Integer, Visual> visuals = new HashMap<>(definitions.size());
        definitions.forEach((state, definition) -> visuals.put(state, visual(definition)));
        final Snapshot updated = new Snapshot(connection, definitions, Map.copyOf(visuals));
        snapshot = updated;
        return updated;
    }

    static Visual visual(final CustomBlockVisual definition) {
        final VoxelShape collision = shape(definition.collisionBoxes());
        final VoxelShape selection = shape(definition.selectionBoxes());
        final boolean fullCollision = Shapes.equal(collision, Shapes.block());
        final boolean largeCollision = !collision.isEmpty() && (collision.bounds().minX < 0 || collision.bounds().minY < 0
            || collision.bounds().minZ < 0 || collision.bounds().maxX > 1 || collision.bounds().maxY > 1 || collision.bounds().maxZ > 1);
        return new Visual(definition, collision, selection, definition.occluding() ? Shapes.block() : Shapes.empty(), fullCollision, largeCollision);
    }

    static VoxelShape shape(final List<CustomBlockVisual.Box> boxes) {
        VoxelShape shape = Shapes.empty();
        for (final CustomBlockVisual.Box box : boxes) {
            if (!Double.isFinite(box.minX()) || !Double.isFinite(box.minY()) || !Double.isFinite(box.minZ())
                || !Double.isFinite(box.maxX()) || !Double.isFinite(box.maxY()) || !Double.isFinite(box.maxZ())
                || box.minX() >= box.maxX() || box.minY() >= box.maxY() || box.minZ() >= box.maxZ()) {
                continue;
            }
            shape = Shapes.or(shape, Shapes.box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
        }
        return shape.optimize();
    }

    public record Visual(CustomBlockVisual definition, VoxelShape collision, VoxelShape selection, VoxelShape occlusion,
                         boolean fullCollision, boolean largeCollision) {
    }

    private record Snapshot(UserConnection connection, Map<Integer, CustomBlockVisual> definitions, Map<Integer, Visual> visuals) {
    }
}
