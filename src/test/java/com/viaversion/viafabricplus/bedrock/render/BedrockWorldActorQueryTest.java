/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Shulker;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockWorldActorQueryTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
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
