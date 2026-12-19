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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.mojang.blaze3d.platform.NativeImage;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import net.minecraft.client.Minecraft;
import com.viaversion.viafabricplus.bedrock.render.BedrockDynamicTexture;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.MapDecorationsMessage;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Draws Bedrock map decorations with their native icons and colors. ViaBedrock lists the native type and color of
 * each Java decoration in order. Types 0 to 15 are cells of the 4 by 4 textures/map/map_icons atlas, and types 17
 * to 29 have one texture each, as in the native map renderer. Until the textures load, or without a native
 * resource context, the Java icons stay.
 */
public final class BedrockMapIcons {
    static final String ATLAS = "textures/map/map_icons";
    private static final List<String> STRUCTURES = List.of("village_desert", "village_plains", "village_savanna",
        "village_snowy", "village_taiga", "jungle_temple", "swamp_hut", "trial_chambers", "abandoned_camp",
        "ancient_city", "mineshaft", "desert_pyramid", "warm_ocean_ruins");
    // Maps that a server stops updating stay until disconnect, like the Java map data they decorate.
    private static final Map<Integer, List<MapDecorationsMessage.Decoration>> DECORATIONS = new HashMap<>();
    private static final Map<String, Identifier> TEXTURES = new HashMap<>();
    private static boolean loading;
    private static long generation;

    private BedrockMapIcons() {}

    public static void accept(final MapDecorationsMessage message) {
        DECORATIONS.put(message.mapId(), message.decorations());
        if (!loading && TEXTURES.isEmpty()) load();
    }

    /** Returns the native icon for a Java decoration, or null to keep the Java icon. */
    public static Icon icon(final int mapId, final int index, final int javaDecorations) {
        final var decorations = DECORATIONS.get(mapId);
        if (decorations == null || decorations.size() != javaDecorations || index >= decorations.size()) return null;
        final var decoration = decorations.get(index);
        final Region region = region(decoration.type());
        if (region == null) return null;
        final Identifier texture = TEXTURES.get(region.path());
        return texture == null ? null : new Icon(texture, region.u0(), region.v0(), region.u1(), region.v1(), decoration.argb());
    }

    /** The native texture region for a decoration type, or null for NoDraw and unknown types. */
    static Region region(final int type) {
        if (type >= 0 && type < 16) {
            final float u = (type & 3) / 4F;
            final float v = (type >> 2) / 4F;
            return new Region(ATLAS, u, v, u + 0.25F, v + 0.25F);
        }
        if (type >= 17 && type < 17 + STRUCTURES.size()) {
            return new Region("textures/map/" + STRUCTURES.get(type - 17), 0, 0, 1, 1);
        }
        return null;
    }

    public static void clear() {
        DECORATIONS.clear();
        generation++;
        loading = false;
        for (final Identifier texture : TEXTURES.values()) Minecraft.getInstance().getTextureManager().release(texture);
        TEXTURES.clear();
    }

    private static void load() {
        loading = true;
        final long expected = generation;
        CompletableFuture.supplyAsync(() -> {
            final Map<String, byte[]> images = new LinkedHashMap<>();
            try {
                final var library = BedrockServerResources.library();
                for (final String path : paths()) {
                    final byte[] file = library.particleTexture(path);
                    if (file == null) continue;
                    final var image = BedrockParticleTexture.read(file);
                    if (image.getWidth() > 256 || image.getHeight() > 256) continue;
                    final var encoded = new ByteArrayOutputStream();
                    ImageIO.write(image, "png", encoded);
                    images.put(path, encoded.toByteArray());
                }
            } catch (final Exception error) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not load native map icons", error);
            }
            return images;
        }).thenAccept(images -> Minecraft.getInstance().execute(() -> {
            if (generation != expected) return;
            for (final var entry : images.entrySet()) {
                try {
                    final NativeImage pixels = NativeImage.read(entry.getValue());
                    final Identifier id = Identifier.fromNamespaceAndPath("viafabricplus-bedrock",
                        "map_icons/" + UUID.randomUUID() + '/' + entry.getKey());
                    Minecraft.getInstance().getTextureManager().registerProvider(id, new BedrockDynamicTexture(id::toString, pixels));
                    TEXTURES.put(entry.getKey(), id);
                } catch (final Exception ignored) {
                    // That icon keeps its Java sprite.
                }
            }
        }));
    }

    private static List<String> paths() {
        final List<String> paths = new ArrayList<>();
        paths.add(ATLAS);
        for (final String structure : STRUCTURES) paths.add("textures/map/" + structure);
        return paths;
    }

    record Region(String path, float u0, float v0, float u1, float v1) {}

    public record Icon(Identifier texture, float u0, float v0, float u1, float v1, int argb) {}
}
