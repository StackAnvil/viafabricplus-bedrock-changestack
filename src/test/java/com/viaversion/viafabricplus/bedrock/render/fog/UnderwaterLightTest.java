/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.fog;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnderwaterLightTest {
    private static final Vector3f TAIGA_WATER = new Vector3f(0x28 / 255F, 0x70 / 255F, 0x82 / 255F);

    @Test
    void settledDaylightBrightensTaigaWaterLikeTheNativeShaderColor() {
        final var light = settle(15, 0);
        // A gdb trace of the 1.26.60.5 client at noon underwater read (0.2398, 0.6715, 0.7794) at +0x424.
        final var color = light.brighten(new Vector3f(TAIGA_WATER));
        assertEquals(0.2398F, color.x, 0.0005F);
        assertEquals(0.6715F, color.y, 0.0005F);
        assertEquals(0.7794F, color.z, 0.0005F);
    }

    @Test
    void nightSkyDarkeningLeavesTheColorNearlyUnchanged() {
        // At midnight the client read sky darkening 11 and settled at vision 0.0769.
        final var color = settle(15, 11).brighten(new Vector3f(TAIGA_WATER));
        assertEquals(0.1569F * 1.0407F, color.x, 0.0005F);
    }

    @Test
    void midnightChannelLightMatchesTheTracedNativeFogColor() {
        // 1.26.60.5 at midnight in a channel with raw light 10: 0x14538ffe0 read vision 0.051282 and smoothed light
        // 0.769231, then turned the dimmed (0.058824, 0.296079, 0.474510) into (0.060661, 0.305327, 0.489332).
        final var color = settle(10, 11).brighten(new Vector3f(0.058824F, 0.296079F, 0.474510F));
        assertEquals(0.060661F, color.x, 0.00005F);
        assertEquals(0.305327F, color.y, 0.00005F);
        assertEquals(0.489332F, color.z, 0.00005F);
    }

    @Test
    void theFirstUnderwaterFrameBarelyBrightens() {
        final var light = new UnderwaterLight();
        light.advance(15, 0);
        assertEquals(TAIGA_WATER.x * 1.00888F, light.brighten(new Vector3f(TAIGA_WATER)).x, 0.0002F);
    }

    private static UnderwaterLight settle(final int light, final int skyDarken) {
        final var underwater = new UnderwaterLight();
        for (int frame = 0; frame < 400; frame++) underwater.advance(light, skyDarken);
        return underwater;
    }
}
