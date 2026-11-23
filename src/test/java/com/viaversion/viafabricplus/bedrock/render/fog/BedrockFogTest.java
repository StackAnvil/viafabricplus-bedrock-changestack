/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.fog;

import java.util.Map;
import net.minecraft.world.level.material.FogType;
import net.raphimc.viabedrock.api.model.FogState;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BedrockFogTest {
    @Test
    void overworldFogUsesNativeDayNightModulationBeforeVisionEffects() {
        final var day = BedrockFog.color(0x204060, Dimension.OVERWORLD, 6000);
        assertEquals(0.1254902035F, day.x(), 0.000001F);
        assertEquals(0.2509804070F, day.y(), 0.000001F);
        assertEquals(0.3764707744F, day.z(), 0.000001F);
        final var night = BedrockFog.color(0x204060, Dimension.OVERWORLD, 18000);
        assertEquals(0.0075294119F, night.x(), 0.000001F);
        assertEquals(0.0150588239F, night.y(), 0.000001F);
        assertEquals(0.0338823721F, night.z(), 0.000001F);
        final var dusk = BedrockFog.color(0x204060, Dimension.OVERWORLD, 13000);
        assertEquals(0.0522189364F, dusk.x(), 0.00001F);
        assertEquals(0.1044378728F, dusk.y(), 0.00001F);
        assertEquals(0.1636722237F, dusk.z(), 0.00001F);
        for (final Dimension dimension : new Dimension[]{Dimension.NETHER, Dimension.END}) {
            assertEquals(day, BedrockFog.color(0x204060, dimension, 18000));
        }
    }

    @Test
    void dryAirCommandsDoNotReplaceUnverifiedFluidOrWeatherDistanceRules() {
        for (final Dimension dimension : Dimension.values()) {
            assertTrue(BedrockFog.supported(dimension, FogType.NONE, 0, 0));
            assertFalse(BedrockFog.supported(dimension, FogType.NONE, 0.5F, 0));
            assertFalse(BedrockFog.supported(dimension, FogType.NONE, 0, 0.5F));
            for (final FogType fluid : new FogType[]{FogType.WATER, FogType.LAVA, FogType.POWDER_SNOW}) {
                assertFalse(BedrockFog.supported(dimension, fluid, 0, 0));
            }
        }
        assertFalse(BedrockFog.supported(null, FogType.NONE, 0, 0));
    }

    @Test
    void livingEndDragonCapsDistanceWithOrWithoutFogCommands() {
        // A 5-chunk view leaves 72 fog blocks, below the dragon's 100-block end.
        for (final var observed : Map.of(80F, 72F, 192F, 100F).entrySet()) {
            final float renderDistance = observed.getKey();
            final var expected = new BedrockFog.Range(0, observed.getValue());
            assertEquals(expected, BedrockFog.range(Dimension.END, true, null, renderDistance));
            for (final var command : new FogState.Distance[]{
                new FogState.Distance(0, 16, 0xFFFFFF, false),
                new FogState.Distance(0, 128, 0xFF0000, false),
                new FogState.Distance(-0.25F, 0.75F, 0, true)
            }) {
                assertEquals(expected, BedrockFog.range(Dimension.END, true, command, renderDistance));
            }
            assertNull(BedrockFog.range(Dimension.END, false, null, renderDistance));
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
            assertEquals(entry.getValue()[0], BedrockFog.range(Dimension.OVERWORLD, false, relative, renderDistance));
            assertEquals(entry.getValue()[1], BedrockFog.range(Dimension.OVERWORLD, false, farFixed, renderDistance));
            assertEquals(new BedrockFog.Range(0, Math.min(32, entry.getValue()[1].end())),
                BedrockFog.range(Dimension.END, false, nearFixed, renderDistance));
        }
    }

    @Test
    void dragonOverrideDoesNotEscapeTheEndOrAnAcceptedNativeContext() {
        final var command = new FogState.Distance(0, 16, 0, false);
        assertNull(BedrockFog.range(null, true, command, 192));
        for (final Dimension dimension : new Dimension[]{Dimension.OVERWORLD, Dimension.NETHER}) {
            assertNull(BedrockFog.range(dimension, true, null, 192));
            assertEquals(new BedrockFog.Range(0, 16), BedrockFog.range(dimension, true, command, 192));
        }
    }
}
