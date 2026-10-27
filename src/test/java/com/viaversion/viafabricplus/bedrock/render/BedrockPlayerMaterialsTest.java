/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.util.List;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockPlayerMaterialsTest {
    @Test
    void keepsSpectatorTranslucentAndHiddenOutlineRoutes() {
        final var state = new AvatarRenderState();
        assertTrue(BedrockPlayerRenderer.usesNativeMaterial(state, true, false));
        assertFalse(BedrockPlayerRenderer.usesNativeMaterial(state, false, false));
        assertFalse(BedrockPlayerRenderer.usesNativeMaterial(state, false, true));
        assertFalse(BedrockPlayerRenderer.usesNativeMaterial(state, true, true));
        state.isSpectator = true;
        assertFalse(BedrockPlayerRenderer.usesNativeMaterial(state, true, false));
        assertFalse(BedrockPlayerRenderer.usesNativeMaterial(state, false, true));
    }

    @Test
    void selectsNativeOpaqueNocullSkinPipelinesWithImmutableDimensionLighting() {
        final var overworld = BedrockActorRenderTypes.selectPipeline(BedrockActorMaterialDefinitions.Material.CUTOUT, false, false);
        final var nether = BedrockActorRenderTypes.selectPipeline(BedrockActorMaterialDefinitions.Material.CUTOUT, false, true);
        assertNotSame(overworld, nether);
        assertSame(overworld, BedrockActorRenderTypes.selectPipeline(BedrockActorMaterialDefinitions.Material.CUTOUT, false, false));
        for (final var pipeline : List.of(overworld, nether)) {
            assertFalse(pipeline.isCull());
            assertTrue(pipeline.getDepthStencilState().writeDepth());
            assertEquals(1, pipeline.getColorTargetStates().size());
            assertTrue(pipeline.getColorTargetStates().getFirst().blendFunction().isEmpty());
        }
        assertSame(BedrockActorRenderTypes.selectPipeline(BedrockActorMaterialDefinitions.Material.CUTOUT, true, false),
            BedrockActorRenderTypes.selectPipeline(BedrockActorMaterialDefinitions.Material.CUTOUT, true, true));
    }
}
