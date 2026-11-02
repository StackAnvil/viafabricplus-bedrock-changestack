/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockPlayerBodyRotationTest {
    @Test
    void settlesFreshNativePlayersFromZeroInsteadOfTheirSpawnYaw() {
        final float[][] cases = {{0F, 0F}, {180F, -130F}, {90F, 40F}, {-90F, -40F}, {-180F, -130F}};
        for (final float[] value : cases) {
            final var control = new BedrockPlayerBodyRotation();
            float body = value[0];
            for (int tick = 0; tick < 25; tick++) {
                body = BedrockPlayerBodyRotation.tick(control.beginTick(true, body), value[0], 0F, 0F, false, false);
            }
            assertEquals(value[1], body);
        }
    }

    @Test
    void preservesEstablishedRotationWhenNativeStateArrivesLate() {
        final var control = new BedrockPlayerBodyRotation();
        assertEquals(135F, control.beginTick(false, 135F));
        assertEquals(120F, control.beginTick(false, 120F));
        float body = BedrockPlayerBodyRotation.tick(control.beginTick(true, 120F), 135F, 0F, 0F, false, false);
        assertEquals(120F, body);
        body = BedrockPlayerBodyRotation.tick(control.beginTick(true, body), 135F, .1F, 0F, false, false);
        assertEquals(165F, body);
    }

    @Test
    void appliesThePlayerSoftLimitAfterAStandingHalfTurn() {
        float body = -45F;
        body = BedrockPlayerBodyRotation.tick(body, 135F, 0F, 0F, false, false);
        assertEquals(-168.75F, body);
        for (int tick = 0; tick < 24; tick++) {
            body = BedrockPlayerBodyRotation.tick(body, 135F, 0F, 0F, false, false);
        }
        assertEquals(-175F, body);
    }

    @Test
    void usesMovementBeyondTheNativeThresholdAndSkipsTheLimitForPassengers() {
        assertEquals(0F, BedrockPlayerBodyRotation.tick(0F, 0F, .05F, 0F, false, true));
        assertEquals(-27F, BedrockPlayerBodyRotation.tick(0F, 0F, .051F, 0F, false, true));
        assertEquals(27F, BedrockPlayerBodyRotation.tick(0F, 90F, .051F, 0F, true, true));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_NATIVE_PLAYER_BODY", matches = ".+")
    void matchesNativePlayerBodyControlAndSystemNormalization() throws Exception {
        final var fixture = JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_NATIVE_PLAYER_BODY"))))
                .getAsJsonObject();
        for (final var value : fixture.getAsJsonArray("cases")) compare(value.getAsJsonObject());
        for (final var sequence : fixture.getAsJsonArray("chains")) {
            for (final var value : sequence.getAsJsonArray()) compare(value.getAsJsonObject());
        }
    }

    private static void compare(final JsonObject row) {
        final float actual = BedrockPlayerBodyRotation.tick(row.get("body").getAsFloat(), row.get("yaw").getAsFloat(),
                row.get("dx").getAsFloat(), row.get("dz").getAsFloat(), row.get("attacking").getAsBoolean(),
                row.get("mounted").getAsBoolean());
        assertEquals(Float.floatToRawIntBits(row.get("result").getAsFloat()), Float.floatToRawIntBits(actual));
    }
}
