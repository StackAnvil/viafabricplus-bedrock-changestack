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

import com.google.gson.JsonPrimitive;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.Bootstrap;
import net.raphimc.viabedrock.api.model.NativeSquidInk;
import net.raphimc.viabedrock.protocol.model.Position3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BedrockSquidInkTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final NativeSquidInk BABY = new NativeSquidInk(new Position3f(-3F, 63F, 2F),
            new Position3f(0F, 0F, -0.25F), 0.475F, 0.475F, true, true);

    @Test
    void inkAppearsAfterActivationAndCannotCrossWorlds() {
        final var level = mock(ClientLevel.class);
        final var particles = mock(ParticleEngine.class);
        final var particle = mock(SingleQuadParticle.class);
        when(particles.createParticle(eq(ParticleTypes.GLOW_SQUID_INK), eq(-3D), eq(63D), eq(2D), anyDouble(),
                doubleThat(dy -> dy > 0D), anyDouble())).thenReturn(particle);
        when(particle.getQuadSize(0F)).thenReturn(0.15F);
        when(level.getGameTime()).thenReturn(109L, 110L);
        BedrockSquidInk.queue(level, 100, BABY);
        BedrockSquidInk.tick(level, particles);
        verifyNoInteractions(particles);
        BedrockSquidInk.tick(level, particles);
        verify(particle, times(8)).setLifetime(intThat(ticks -> ticks >= 24 && ticks <= 120));
        verify(particle, times(8)).scale(2F);
        verify(particle, times(8)).setColor(floatThat(r -> r >= 0.2F && r <= 0.25F),
                floatThat(g -> g >= 0.8F && g <= 0.85F), floatThat(b -> b >= 0.6F && b <= 0.65F));

        clearInvocations(particles);
        BedrockSquidInk.queue(level, 110, BABY);
        BedrockSquidInk.tick(mock(ClientLevel.class), particles);
        when(level.getGameTime()).thenReturn(121L);
        BedrockSquidInk.tick(level, particles);
        verifyNoInteractions(particles);
    }

    @Test
    void authoredEmitterReadsNestedColorAndMotionValues() throws IOException {
        final var context = BedrockSquidInk.environment(BABY, false);
        assertEquals(0.8F, evaluate(context, "variable.color.g"));
        assertEquals(-0.25F, evaluate(context, "variable.direction_vector.z"));
        assertEquals(0.475F, evaluate(context, "variable.aabb_dimension.x"));
        assertEquals(-3F, evaluate(context, "variable.is_outside_water * -3"));
    }

    private static float evaluate(final BedrockMolang context, final String expression) throws IOException {
        return context.evaluate(BedrockMolang.Program.parse(new JsonPrimitive(expression), 0), 0);
    }
}
