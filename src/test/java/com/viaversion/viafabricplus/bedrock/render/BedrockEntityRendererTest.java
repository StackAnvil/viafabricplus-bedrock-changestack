/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

final class BedrockEntityRendererTest {

    @Test
    void ignoresVanillaRenderStates() {
        final var context = new EntityRendererProvider.Context(
            null, null, null, null, null, null, null, null, null, null, null
        );
        final var renderer = new BedrockEntityRenderer(context);

        assertDoesNotThrow(() -> renderer.submit(new EntityRenderState(), null, null, null));
    }

}
