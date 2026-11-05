/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.camera;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BedrockPlayerFovTest {
    // Golden bits execute the original 1.26.60.5 function 0x146da59a0 with controlled actor getters.
    @Test
    void standingSprintingAndFlightUseNativeMovementProjection() {
        bits(0x3f8ccccd, value(.1F, .1F, false, -1, 1F, false, 0));
        bits(0x3fa3d70a, value(.13F, .1F, false, -1, 1F, false, 0));
        bits(0x3fcbc6a8, value(.182F, .1F, false, -1, 1F, false, 0));
        bits(0x4021eb86, value(.3F, .1F, true, -1, 1F, false, 0));
    }

    @Test
    void slownessReplacesTheMovementRatioAndSwimBoostComposesAfterward() {
        bits(0x3f800000, value(.01F, .1F, false, 0, 1F, false, 0));
        bits(0x3f666666, value(.01F, .1F, false, 1, 1F, false, 0));
        bits(0x3c23d70a, value(.01F, .1F, false, 255, 1F, false, 0));
        bits(0x3f7d70a4, value(.01F, .1F, true, 1, 1F, false, 0));
        bits(0x3f9ae148, value(.1F, .1F, false, -1, 2F, false, 0));
    }

    @Test
    void bowChargeSquaresBeforeClampingAndStopsNarrowingAtFullDraw() {
        bits(0x3f87851f, value(.1F, .1F, false, -1, 1F, true, 10));
        bits(0x3f87851f, value(.1F, .1F, false, -1, 1F, true, -10));
        bits(0x3f6f5c2a, value(.1F, .1F, false, -1, 1F, true, 20));
        bits(0x3f6f5c2a, value(.1F, .1F, false, -1, 1F, true, 100));
    }

    @Test
    void disablingGameplayFovRetainsTheIndependentScopeOverride() {
        assertEquals(1F, BedrockPlayerFov.modifier(false, true, .3F, 0F, 1, 2F, true, 20, false));
        assertEquals(.1F, BedrockPlayerFov.modifier(false, true, .3F, 0F, 1, 2F, true, 20, true));
        assertEquals(.1F, BedrockPlayerFov.modifier(true, false, .1F, .1F, -1, 1F, false, 0, true));
    }

    @Test
    void extremeWalkingSpeedsReachTheProjectionWithoutReplacingTheirHistory() {
        assertEquals(Float.POSITIVE_INFINITY, value(.1F, 0F, false, -1, 1F, false, 0));
        assertTrue(Float.isNaN(value(0F, 0F, false, -1, 1F, false, 0)));
        bits(0x44162001, value(.1F, .0001F, false, -1, 1F, false, 0));
        assertEquals(.5F, value(0F, .1F, false, -1, 1F, false, 0));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_PLAYER_FOV", matches = ".+")
    void matchesTheExecutablePlayerModifierCases() throws Exception {
        final var fixture = JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_PLAYER_FOV")))).getAsJsonObject();
        for (final var entry : fixture.getAsJsonArray("cases")) {
            final var row = entry.getAsJsonObject();
            final var input = row.getAsJsonObject("inputs");
            final float actual = BedrockPlayerFov.modifier(input.get("effects").getAsBoolean(),
                    input.get("flying").getAsBoolean(), input.get("movement").getAsFloat(), input.get("walking").getAsFloat(),
                    input.get("slowness").isJsonNull() ? -1 : input.get("slowness").getAsInt(),
                    input.get("swim").getAsFloat(), !input.get("item").isJsonNull() && "bow".equals(input.get("item").getAsString()),
                    input.get("ticks").getAsInt(), input.get("firstPerson").getAsBoolean() && input.get("scope").getAsBoolean());
            final int expected = (int) Long.parseUnsignedLong(row.get("bits").getAsString(), 16);
            if (Float.isNaN(Float.intBitsToFloat(expected))) assertTrue(Float.isNaN(actual), row.get("name").getAsString());
            else assertEquals(expected, Float.floatToRawIntBits(actual), row.get("name").getAsString());
        }
    }

    private static float value(final float movement, final float walking, final boolean flying, final int slowness,
                               final float swim, final boolean bow, final int ticks) {
        return BedrockPlayerFov.modifier(true, flying, movement, walking, slowness, swim, bow, ticks, false);
    }

    private static void bits(final int expected, final float actual) {
        assertEquals(expected, Float.floatToRawIntBits(actual));
    }
}
