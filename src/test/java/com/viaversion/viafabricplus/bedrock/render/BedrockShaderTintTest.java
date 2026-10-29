/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockShaderTintTest {
    @Test
    void scopesPreparedTintAcrossNestedJavaDrawsThreadsAndFailure() {
        final var tint = new BedrockActorTint(.2F, .7F, .4F, 0F);
        final var failure = new IllegalStateException();
        assertNull(BedrockShaderTint.current());
        BedrockShaderTint.bind(tint, () -> {
            assertSame(tint, BedrockShaderTint.current());
            assertNull(CompletableFuture.supplyAsync(BedrockShaderTint::current).join());
            assertSame(failure, assertThrows(IllegalStateException.class,
                () -> BedrockShaderTint.bind(null, () -> {
                    assertNull(BedrockShaderTint.current());
                    throw failure;
                })));
            assertSame(tint, BedrockShaderTint.current());
        });
        assertNull(BedrockShaderTint.current());
    }
}
