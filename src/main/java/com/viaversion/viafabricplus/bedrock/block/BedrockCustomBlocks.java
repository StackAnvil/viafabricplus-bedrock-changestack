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

package com.viaversion.viafabricplus.bedrock.block;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.connection.UserConnection;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.CustomBlockVisual;
import net.raphimc.viabedrock.api.model.CustomBlockProperties;
import net.raphimc.viabedrock.api.model.NativeBlockGeometry;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Session-specific shapes for block states reserved by the resource-pack converter. */
public final class BedrockCustomBlocks {

    private static volatile Snapshot snapshot = new Snapshot(null, Map.of(), Map.of(), Map.of(), false);

    private static volatile Owner user = new Owner(null, null);

    private record Owner(@Nullable Object connection, @Nullable UserConnection user) {}

    private BedrockCustomBlocks() {
    }

    public static void clear() {
        snapshot = new Snapshot(null, Map.of(), Map.of(), Map.of(), false);
    }

    public static @Nullable Visual current(final BlockState state) {
        final Snapshot current = currentSnapshot();
        return current == null ? null : visual(current, state);
    }

    private static @Nullable Visual visual(final Snapshot current, final BlockState state) {
        // Chunk meshing asks every state for its shapes and light, so each state remembers its lookup per snapshot.
        // One immutable holder keeps the snapshot and its result together across meshing threads.
        final var holder = (CachedState) state;
        final CachedVisual cached = holder.viaFabricPlusBedrock$customVisual();
        if (cached != null && cached.snapshot() == current) return cached.visual();
        final Visual visual = current.visuals().isEmpty() ? null : current.visuals().get(BedrockCarrierBlock.visualId(state));
        holder.viaFabricPlusBedrock$customVisual(new CachedVisual(current, visual));
        return visual;
    }

    /** Block state storage for its custom visual, implemented on BlockStateBase. */
    public interface CachedState {
        @Nullable CachedVisual viaFabricPlusBedrock$customVisual();

        void viaFabricPlusBedrock$customVisual(CachedVisual visual);
    }

    public record CachedVisual(Object snapshot, @Nullable Visual visual) {}

    /**
     * Whether a state's custom collision leaves its block, resolved against the current session once, or null when no
     * custom block's collision does. A collision query asks this for every cell it walks.
     */
    public static @Nullable Predicate<BlockState> extendedCollisions() {
        final Snapshot current = currentSnapshot();
        if (current == null || !current.extendedCollision()) return null;
        return state -> {
            final Visual visual = visual(current, state);
            return visual != null && visual.largeCollision();
        };
    }

    private static final Object NO_SESSION = new Object();

    /** An object that changes whenever the custom block definitions do. */
    public static Object generation() {
        final Snapshot current = currentSnapshot();
        return current != null ? current : NO_SESSION;
    }

    private static @Nullable Snapshot currentSnapshot() {
        if (Minecraft.getInstance() == null || Minecraft.getInstance().getConnection() == null) {
            return null;
        }
        final Object owner = Minecraft.getInstance().getConnection().getConnection();
        // Resolving the Via connection compares protocol versions, and this runs for every block state lookup.
        Owner known = user;
        if (known.connection() != owner || known.user() == null) {
            known = new Owner(owner, ViaFabricPlus.api().userConnection());
            user = known;
        }
        final UserConnection connection = known.user();
        final ResourcePackStorage storage = connection != null ? connection.get(ResourcePackStorage.class) : null;
        final Map<Integer, CustomBlockVisual> direct = storage != null ? storage.getCustomBlockVisuals() : Map.of();
        final Map<Integer, CustomBlockProperties> remote = BedrockCustomBlockResources.current();
        Snapshot current = snapshot;
        if (current.connection() != owner || current.direct() != direct || current.remote() != remote) {
            current = createSnapshot(owner, direct, remote);
        }
        return current;
    }

    private static synchronized Snapshot createSnapshot(final Object connection, final Map<Integer, CustomBlockVisual> direct,
                                                        final Map<Integer, CustomBlockProperties> remote) {
        final Snapshot current = snapshot;
        if (current.connection() == connection && current.direct() == direct && current.remote() == remote) {
            return current;
        }
        final Map<Integer, Visual> visuals = new HashMap<>();
        if (!direct.isEmpty()) {
            direct.forEach((state, definition) -> visuals.put(state, visual(CustomBlockProperties.of(definition))));
        } else {
            remote.forEach((state, definition) -> visuals.put(state, visual(definition)));
        }
        final Snapshot updated = new Snapshot(connection, direct, remote, Map.copyOf(visuals), visuals.values().stream().anyMatch(Visual::largeCollision));
        snapshot = updated;
        return updated;
    }

    static Visual visual(final CustomBlockProperties definition) {
        final VoxelShape collision = shape(definition.collisionBoxes());
        final VoxelShape selection = shape(definition.selectionBoxes());
        final boolean fullCollision = Shapes.equal(collision, Shapes.block());
        final var offset = definition.randomOffset();
        final boolean largeCollision = !collision.isEmpty() && (collision.bounds().minX + Math.floor(offset.x().min()) < 0
            || collision.bounds().minY + Math.floor(offset.y().min()) < 0 || collision.bounds().minZ + Math.floor(offset.z().min()) < 0
            || collision.bounds().maxX + Math.floor(offset.x().max()) > 1 || collision.bounds().maxY + Math.floor(offset.y().max()) > 1
            || collision.bounds().maxZ + Math.floor(offset.z().max()) > 1);
        return new Visual(definition, collision, selection, definition.occluding() ? Shapes.block() : Shapes.empty(), fullCollision, largeCollision);
    }

    static VoxelShape shape(final List<CustomBlockVisual.Box> boxes) {
        VoxelShape shape = Shapes.empty();
        for (final CustomBlockVisual.Box box : boxes) {
            shape = Shapes.or(shape, Shapes.box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
        }
        return shape.optimize();
    }

    public static VoxelShape cameraShape(final NativeBlockGeometry geometry, final BlockPos pos) {
        return cameraShape(geometry.cameraBoxesAt(pos.getX(), pos.getY(), pos.getZ()), pos);
    }

    private static VoxelShape cameraShape(final List<CustomBlockVisual.Box> boxes, final BlockPos pos) {
        final var shape = localShape(boxes, pos);
        return shape.isEmpty() ? shape : Shapes.create(shape.bounds());
    }

    private static VoxelShape localShape(final List<CustomBlockVisual.Box> boxes, final BlockPos pos) {
        VoxelShape shape = Shapes.empty();
        for (final var box : boxes) {
            shape = Shapes.or(shape, Shapes.box(box.minX() - pos.getX(), box.minY() - pos.getY(), box.minZ() - pos.getZ(),
                box.maxX() - pos.getX(), box.maxY() - pos.getY(), box.maxZ() - pos.getZ()));
        }
        return shape.optimize();
    }

    public record Visual(CustomBlockProperties definition, VoxelShape collision, VoxelShape selection, VoxelShape occlusion,
                         boolean fullCollision, boolean largeCollision) {

        public Vec3 offset(final BlockPos pos) {
            final var offset = this.definition.randomOffset().at(pos.getX(), pos.getY(), pos.getZ());
            return new Vec3(offset.x(), offset.y(), offset.z());
        }

        public VoxelShape collision(final BlockPos pos) {
            return localShape(this.definition.collisionBoxesAt(pos.getX(), pos.getY(), pos.getZ()), pos);
        }

        public VoxelShape selection(final BlockPos pos) {
            return localShape(this.definition.selectionBoxesAt(pos.getX(), pos.getY(), pos.getZ()), pos);
        }

        public VoxelShape camera(final BlockPos pos) {
            return cameraShape(this.definition.cameraBoxesAt(pos.getX(), pos.getY(), pos.getZ()), pos);
        }


    }

    private record Snapshot(Object connection, Map<Integer, CustomBlockVisual> direct, Map<Integer, CustomBlockProperties> remote, Map<Integer, Visual> visuals, boolean extendedCollision) {
    }
}
