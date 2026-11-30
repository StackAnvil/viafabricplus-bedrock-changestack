/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.fog;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.material.FogType;
import net.raphimc.viabedrock.api.model.FogState;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BedrockFogTest {
    @Test
    void overworldFogUsesNativeDayNightModulationBeforeVisionEffects() {
        final var day = BedrockFog.color(rgb(0x204060), Dimension.OVERWORLD, 6000);
        assertEquals(0.1254902035F, day.x(), 0.000001F);
        assertEquals(0.2509804070F, day.y(), 0.000001F);
        assertEquals(0.3764707744F, day.z(), 0.000001F);
        final var night = BedrockFog.color(rgb(0x204060), Dimension.OVERWORLD, 18000);
        assertEquals(0.0075294119F, night.x(), 0.000001F);
        assertEquals(0.0150588239F, night.y(), 0.000001F);
        assertEquals(0.0338823721F, night.z(), 0.000001F);
        final var dusk = BedrockFog.color(rgb(0x204060), Dimension.OVERWORLD, 13000);
        assertEquals(0.0522189364F, dusk.x(), 0.00001F);
        assertEquals(0.1044378728F, dusk.y(), 0.00001F);
        assertEquals(0.1636722237F, dusk.z(), 0.00001F);
        for (final Dimension dimension : new Dimension[]{Dimension.NETHER, Dimension.END}) {
            assertEquals(day, BedrockFog.color(rgb(0x204060), dimension, 18000));
        }
    }

    @Test
    void cameraMediumFollowsNativeFluidOrderAndKeepsJavaWeatherFog() {
        for (final Dimension dimension : Dimension.values()) {
            assertEquals("air", BedrockFog.medium(dimension, FogType.NONE, false, 0, 0));
            assertNull(BedrockFog.medium(dimension, FogType.NONE, false, 0.5F, 0));
            assertNull(BedrockFog.medium(dimension, FogType.NONE, false, 0, 0.5F));
            assertEquals("water", BedrockFog.medium(dimension, FogType.WATER, true, 1, 1));
            assertEquals("lava", BedrockFog.medium(dimension, FogType.LAVA, false, 1, 1));
            assertEquals("powder_snow", BedrockFog.medium(dimension, FogType.POWDER_SNOW, false, 1, 1));
            // Spectators see through lava and powder snow, but not water.
            assertEquals("air", BedrockFog.medium(dimension, FogType.LAVA, true, 0, 0));
            assertEquals("air", BedrockFog.medium(dimension, FogType.POWDER_SNOW, true, 0, 0));
        }
        assertNull(BedrockFog.medium(null, FogType.WATER, false, 0, 0));
    }

    @Test
    void submergedCameraShortensTheFogDistanceThatScalesAndCapsFog() {
        // Fog distance -> submerged distance: distance - (clamp(distance / 2, 48, 160) - 36).
        final Map<Float, Float> observed = Map.of(30F, 18F, 72F, 60F, 176F, 124F, 496F, 372F);
        for (final var entry : observed.entrySet()) {
            assertEquals(entry.getValue(), BedrockFog.submergedDistance(entry.getKey()));
        }
        final var state = new FogState(List.of(), Map.of(), Map.of("water", new FogState.Distance(0, 1, 0x44AFF5, true)));
        final float submerged = BedrockFog.submergedDistance(BedrockFog.fogDistance(192));
        final var water = FogStack.resolve(state, "water", List.of(), submerged);
        assertEquals(new BedrockFog.Range(0, 124), BedrockFog.range(Dimension.OVERWORLD, false, water, submerged));
        final var fixed = FogStack.resolve(new FogState(List.of(), Map.of(),
            Map.of("water", new FogState.Distance(100, 200, 0, false))), "water", List.of(), submerged);
        // The start limit is 124 - clamp((124 - 40) / 2, 4, 96) = 82.
        assertEquals(new BedrockFog.Range(82, 124), BedrockFog.range(Dimension.OVERWORLD, false, fixed, submerged));
    }

    @Test
    void livingEndDragonCapsDistanceWithOrWithoutFogCommands() {
        // A 5-chunk view leaves 72 fog blocks, below the dragon's 100-block end.
        for (final var observed : Map.of(80F, 72F, 192F, 100F).entrySet()) {
            final float renderDistance = observed.getKey();
            final var expected = new BedrockFog.Range(0, observed.getValue());
            assertEquals(expected, BedrockFog.range(Dimension.END, true, null, BedrockFog.fogDistance(renderDistance)));
            for (final var command : new FogState.Distance[]{
                new FogState.Distance(0, 16, 0xFFFFFF, false),
                new FogState.Distance(0, 128, 0xFF0000, false),
                new FogState.Distance(-0.25F, 0.75F, 0, true)
            }) {
                assertEquals(expected, BedrockFog.range(Dimension.END, true, setting(command, renderDistance), BedrockFog.fogDistance(renderDistance)));
            }
            assertNull(BedrockFog.range(Dimension.END, false, null, BedrockFog.fogDistance(renderDistance)));
        }
    }

    @Test
    void fogSettingsScaleByAndStayWithinTheNativeFogDistance() {
        final var relative = new FogState.Distance(0.5F, 1, 0, true);
        final var farFixed = new FogState.Distance(300, 1024, 0, false);
        final var nearFixed = new FogState.Distance(0, 32, 0, false);
        // Render distance in blocks -> {relative, far fixed} ranges; margins are 1/16, 8 and 16 blocks.
        final Map<Float, BedrockFog.Range[]> observed = Map.of(
            32F, new BedrockFog.Range[]{new BedrockFog.Range(15, 30), new BedrockFog.Range(26, 30)},
            64F, new BedrockFog.Range[]{new BedrockFog.Range(30, 60), new BedrockFog.Range(50, 60)},
            80F, new BedrockFog.Range[]{new BedrockFog.Range(36, 72), new BedrockFog.Range(56, 72)},
            192F, new BedrockFog.Range[]{new BedrockFog.Range(88, 176), new BedrockFog.Range(108, 176)},
            512F, new BedrockFog.Range[]{new BedrockFog.Range(248, 496), new BedrockFog.Range(300, 496)});
        for (final var entry : observed.entrySet()) {
            final float renderDistance = entry.getKey();
            final float distance = BedrockFog.fogDistance(renderDistance);
            assertEquals(entry.getValue()[0], BedrockFog.range(Dimension.OVERWORLD, false, setting(relative, renderDistance), distance));
            assertEquals(entry.getValue()[1], BedrockFog.range(Dimension.OVERWORLD, false, setting(farFixed, renderDistance), distance));
            assertEquals(new BedrockFog.Range(0, Math.min(32, entry.getValue()[1].end())),
                BedrockFog.range(Dimension.END, false, setting(nearFixed, renderDistance), distance));
        }
    }

    @Test
    void dragonOverrideDoesNotEscapeTheEndOrAnAcceptedNativeContext() {
        final var command = setting(new FogState.Distance(0, 16, 0, false), 192);
        final float distance = BedrockFog.fogDistance(192);
        assertNull(BedrockFog.range(null, true, command, distance));
        for (final Dimension dimension : new Dimension[]{Dimension.OVERWORLD, Dimension.NETHER}) {
            assertNull(BedrockFog.range(dimension, true, null, distance));
            assertEquals(new BedrockFog.Range(0, 16), BedrockFog.range(dimension, true, command, distance));
        }
    }

    private static FogSetting setting(final FogState.Distance air, final float renderDistance) {
        final var state = new FogState(List.of(), Map.of(), Map.of("air", air));
        return FogStack.resolve(state, "air", List.of(), BedrockFog.fogDistance(renderDistance));
    }

    private static Vector3f rgb(final int color) {
        return new Vector3f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F);
    }
}
