/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.google.gson.JsonParser;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.NativeActorMessage;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockWorldActorQueryTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void capturesMotionAndFluidQueriesWithoutRetainingMutableEntityInputs() {
        final var entity = mock(Entity.class);
        when(entity.getDeltaMovement()).thenReturn(new Vec3(2, -0D, -3));
        when(entity.isInLava()).thenReturn(true);
        final var actor = actor(EnumSet.of(ActorFlags.SITTING, ActorFlags.HAS_DASH_COOLDOWN, ActorFlags.SADDLED));
        final var input = new BedrockActorFrame(0, 0, 0, 0, 0).input(actor);
        final var queries = BedrockWorldActorRenderer.actorQueries(entity, actor, 0, 0, input.queries());
        when(entity.getDeltaMovement()).thenReturn(new Vec3(0, 1, 0));
        when(entity.isInLava()).thenReturn(false);
        assertEquals(0x80000000, Float.floatToRawIntBits((Float) queries.get("vertical_speed")));
        assertEquals(true, queries.get("is_in_lava"));
        assertEquals(true, queries.get("is_sitting"));
        assertEquals(true, queries.get("has_dash_cooldown"));
        assertEquals(true, queries.get("is_saddled"));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_NATIVE_ACTOR_QUERIES", matches = ".+")
    void matchesNativeMotionAndStatusQueriesForLiveActorContexts() throws Exception {
        final var fixture = JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_NATIVE_ACTOR_QUERIES"))))
                .getAsJsonObject();
        final var entity = mock(Entity.class);
        for (final var value : fixture.getAsJsonArray("cases")) {
            final var row = value.getAsJsonObject();
            if (!row.get("bound").getAsBoolean() || row.get("generation").getAsString().equals("stale")) continue;
            final var flags = EnumSet.noneOf(ActorFlags.class);
            if (row.get("sitting").getAsBoolean()) flags.add(ActorFlags.SITTING);
            if (row.get("dashCooldown").getAsBoolean()) flags.add(ActorFlags.HAS_DASH_COOLDOWN);
            if (row.get("saddled").getAsBoolean()) flags.add(ActorFlags.SADDLED);
            final var actor = actor(flags);
            final var motion = row.getAsJsonArray("motion");
            when(entity.getDeltaMovement()).thenReturn(new Vec3(motion.get(0).getAsFloat(), motion.get(1).getAsFloat(), motion.get(2).getAsFloat()));
            when(entity.isInLava()).thenReturn(row.get("inLava").getAsBoolean());
            final var input = new BedrockActorFrame(0, 0, 0, 0, 0).input(actor);
            final var queries = BedrockWorldActorRenderer.actorQueries(entity, actor, 0, 0, input.queries());
            for (final var expected : row.getAsJsonObject("queries").entrySet()) {
                final Object result = queries.get(expected.getKey());
                final float actual = result instanceof Boolean state ? state ? 1F : 0F : ((Number) result).floatValue();
                assertEquals(Float.floatToRawIntBits(expected.getValue().getAsFloat()), Float.floatToRawIntBits(actual));
            }
        }
    }

    private static NativeActorMessage.Snapshot actor(final java.util.Set<ActorFlags> flags) {
        return new NativeActorMessage.Snapshot(UUID.randomUUID(), UUID.randomUUID(), false, 1,
                "minecraft:camel", "", 1, flags, 0, 0, null, Map.of());
    }

    @Test
    void capturesFrameDeltasWithoutRetainingTheWeakEntityKey() throws Exception {
        final var entity = mock(Entity.class);
        when(entity.getX()).thenReturn(11.25);
        when(entity.getY()).thenReturn(-2.5);
        when(entity.getZ()).thenReturn(7.75);
        entity.xo = 10;
        entity.yo = -3;
        entity.zo = 8;
        final var delta = BedrockWorldActorRenderer.positionDeltaQuery(entity);
        when(entity.getX()).thenReturn(500D);
        entity.xo = 0;
        assertEquals(1.25, delta.evaluate(List.of(0)));
        assertEquals(.5, delta.evaluate(List.of(1)));
        assertEquals(-.25, delta.evaluate(List.of(2)));
        assertEquals(0D, ((Number) delta.evaluate(List.of(3))).doubleValue());
        for (final var field : delta.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) continue;
            field.setAccessible(true);
            assertFalse(field.get(delta) instanceof Entity);
        }
    }
    @Test
    void bindsShulkerVariablesToInterpolatedPeekAndAttachmentMetadata() {
        final var shulker = mock(Shulker.class);
        when(shulker.getClientPeekAmount(.25F)).thenReturn(.375F);
        for (final var face : Direction.values()) {
            when(shulker.getAttachFace()).thenReturn(face);
            final var variables = BedrockWorldActorRenderer.actorVariables(shulker, .25F);
            assertEquals(.375F, variables.get("shulker.peekamount"));
            assertEquals((float) face.get3DDataValue(), variables.get("shulker.facingdirection"));
        }
        assertTrue(BedrockWorldActorRenderer.actorVariables(mock(Entity.class), 0).isEmpty());
    }

}
