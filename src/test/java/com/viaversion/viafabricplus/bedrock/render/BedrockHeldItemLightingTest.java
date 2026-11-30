/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.lang.reflect.Proxy;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.LightLayer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockHeldItemLightingTest {
    private static final BlockPos ANCHOR = new BlockPos(8, 64, 8);

    @Test
    void brighterNeighbourWinsOverTheAnchorCell() {
        final BlockAndLightGetter level = level(
                Map.of(ANCHOR, 3, ANCHOR.east(), 14),
                Map.of(ANCHOR, 5, ANCHOR.east(), 5));
        assertEquals(LightCoordsUtil.pack(14, 5), BedrockHeldItemLighting.packedLight(level, ANCHOR));
    }

    @Test
    void blockAndSkyMaximaComeFromDifferentNeighbours() {
        final BlockAndLightGetter level = level(
                Map.of(ANCHOR, 3, ANCHOR.east(), 14, ANCHOR.above(), 4),
                Map.of(ANCHOR, 5, ANCHOR.east(), 2, ANCHOR.above(), 12));
        final int packed = BedrockHeldItemLighting.packedLight(level, ANCHOR);
        assertEquals(LightCoordsUtil.pack(14, 12), packed);
        assertEquals(14, LightCoordsUtil.block(packed));
        assertEquals(12, LightCoordsUtil.sky(packed));
    }

    @Test
    void cellsOutsideTheLoadedLevelKeepTheirDefault() {
        // Native light sample 0x1432d0fd0 returns the level default outside loaded cells. A cell
        // above the build height must therefore contribute that default instead of being skipped.
        final BlockPos top = new BlockPos(8, 319, 8);
        final BlockAndLightGetter level = level(Map.of(top, 4), Map.of(top, 7), 0, 15);
        assertEquals(LightCoordsUtil.pack(4, 15), BedrockHeldItemLighting.packedLight(level, top));
    }

    @Test
    void packingMatchesTheSharedUtilityForTheSampledMaxima() {
        final BlockAndLightGetter level = level(
                Map.of(ANCHOR.west(), 6, ANCHOR.above(), 2),
                Map.of(ANCHOR.west(), 1, ANCHOR.above(), 9));
        assertEquals(LightCoordsUtil.pack(6, 9), BedrockHeldItemLighting.packedLight(level, ANCHOR));
        assertEquals(LightCoordsUtil.pack(0, 0),
                BedrockHeldItemLighting.packedLight(level(Map.of(), Map.of()), ANCHOR));
    }

    private static BlockAndLightGetter level(final Map<BlockPos, Integer> block, final Map<BlockPos, Integer> sky) {
        return level(block, sky, 0, 0);
    }

    /** Scripts the block and sky level per cell and answers a per-level default elsewhere. */
    private static BlockAndLightGetter level(final Map<BlockPos, Integer> block, final Map<BlockPos, Integer> sky,
                                             final int defaultBlock, final int defaultSky) {
        return (BlockAndLightGetter) Proxy.newProxyInstance(
                BlockAndLightGetter.class.getClassLoader(),
                new Class<?>[]{BlockAndLightGetter.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getBrightness" -> {
                        final LightLayer layer = (LightLayer) arguments[0];
                        final BlockPos pos = (BlockPos) arguments[1];
                        yield layer == LightLayer.BLOCK
                                ? block.getOrDefault(pos, defaultBlock)
                                : sky.getOrDefault(pos, defaultSky);
                    }
                    case "toString" -> "FakeLight";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == arguments[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
