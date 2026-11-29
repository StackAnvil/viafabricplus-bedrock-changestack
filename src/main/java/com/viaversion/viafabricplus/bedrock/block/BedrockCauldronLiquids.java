/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.raphimc.viabedrock.api.model.CauldronLiquidMessage;

import java.util.List;
import java.util.OptionalInt;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bedrock colors water cauldrons that hold a potion or dye. Java water cauldrons have no block entity, so the
 * native color is kept per position and replaces the Java water tint there. Plain water keeps the Java tint.
 */
public final class BedrockCauldronLiquids {
    // Section builds read the colors off the render thread.
    private static final Map<Long, Integer> COLORS = new ConcurrentHashMap<>();
    private static volatile Wrapped wrapped;

    private BedrockCauldronLiquids() {}

    public static void accept(final CauldronLiquidMessage message) {
        final var position = message.position();
        final long key = BlockPos.asLong(position.x(), position.y(), position.z());
        final var level = Minecraft.getInstance().level;
        if (store(key, color(message)) && level != null) {
            level.setSectionDirtyWithNeighbors(SectionPos.blockToSectionCoord(position.x()),
                SectionPos.blockToSectionCoord(position.y()), SectionPos.blockToSectionCoord(position.z()));
        }
    }

    /** Returns whether the color at that position changed, so its section needs a rebuild. */
    static boolean store(final long key, final OptionalInt color) {
        final Integer previous = color.isPresent() ? COLORS.put(key, color.getAsInt()) : COLORS.remove(key);
        return color.isPresent() ? previous == null || previous != color.getAsInt() : previous != null;
    }

    private static OptionalInt color(final CauldronLiquidMessage message) {
        return switch (message.kind()) {
            case WATER -> OptionalInt.empty();
            case DYE -> OptionalInt.of(message.argb());
            case POTION -> potionColor(message.potion());
        };
    }

    /** Bedrock mixes visible effect colors by amplifier + 1, the same rule as Java potion contents. */
    private static OptionalInt potionColor(final String potion) {
        final var level = Minecraft.getInstance().level;
        final Identifier id = Identifier.tryParse(potion);
        if (level == null || id == null) return OptionalInt.empty();
        return level.registryAccess().lookupOrThrow(Registries.POTION).get(ResourceKey.create(Registries.POTION, id))
            .map(holder -> OptionalInt.of(new PotionContents(holder).getColor()))
            .orElse(OptionalInt.empty());
    }

    /**
     * Wraps the Java water cauldron tint so native liquid colors replace it where the server set one. The wrapper
     * reads the colors when a section builds, so a caller may keep it.
     */
    public static List<BlockTintSource> tint(final List<BlockTintSource> java) {
        if (java.isEmpty()) return java;
        Wrapped current = wrapped;
        if (current == null || current.java != java) {
            current = new Wrapped(java, wrap(java.getFirst()));
            wrapped = current;
        }
        return current.tint;
    }

    private static List<BlockTintSource> wrap(final BlockTintSource water) {
        return List.of(new BlockTintSource() {
            @Override
            public int color(final BlockState state) {
                return water.color(state);
            }

            @Override
            public int colorInWorld(final BlockState state, final BlockAndTintGetter level, final BlockPos pos) {
                final Integer color = COLORS.get(pos.asLong());
                return color != null ? color : water.colorInWorld(state, level, pos);
            }

            @Override
            public int colorAsTerrainParticle(final BlockState state, final BlockAndTintGetter level, final BlockPos pos) {
                return water.colorAsTerrainParticle(state, level, pos);
            }

            @Override
            public Set<Property<?>> relevantProperties() {
                return water.relevantProperties();
            }
        });
    }

    public static void clear() {
        COLORS.clear();
    }

    private record Wrapped(List<BlockTintSource> java, List<BlockTintSource> tint) {}
}
