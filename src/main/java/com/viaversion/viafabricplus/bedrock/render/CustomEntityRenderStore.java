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

package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.settings.base.FeelFeature;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.raphimc.viabedrock.api.model.entity.CustomEntity;
import net.raphimc.viabedrock.api.model.NativeCustomEntityMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;

/** Publishes immutable actor render state across the protocol and render threads. */
public final class CustomEntityRenderStore {

    private static final Map<UUID, RenderData> MODELS = new ConcurrentHashMap<>();

    private static volatile long generation;

    private CustomEntityRenderStore() {
    }

    public static void accept(final Connection connection, final NativeCustomEntityMessage message) {
        final long receivedGeneration = generation;
        Minecraft.getInstance().execute(() -> {
            final var listener = Minecraft.getInstance().getConnection();
            if (generation == receivedGeneration && connection.isConnected()
                    && listener != null && listener.getConnection() == connection) {
                apply(message);
            }
        });
    }

    static void apply(final NativeCustomEntityMessage message) {
        if (message instanceof NativeCustomEntityMessage.Snapshot snapshot) {
            MODELS.put(snapshot.uuid(), new RenderData(snapshot.identifier(), snapshot.scale(), snapshot.models()));
        } else if (message instanceof NativeCustomEntityMessage.Remove remove) {
            MODELS.remove(remove.uuid());
        }
    }

    public static RenderData get(final UUID uuid) {
        if (!FeelFeature.NATIVE_CUSTOM_ENTITIES.enabled()) return null;
        return MODELS.get(uuid);
    }

    public static void clear() {
        generation++;
        MODELS.clear();
    }

    public record RenderData(String identifier, float scale, List<CustomEntity.EvaluatedModel> models) {
    }

}
