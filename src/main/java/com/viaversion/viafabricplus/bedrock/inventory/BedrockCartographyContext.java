/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.inventory;

import com.viaversion.viafabricplus.bedrock.screen.BedrockCartographyScreen;
import com.viaversion.viafabricplus.bedrock.screen.container.BedrockNativeContainerScreen;
import net.minecraft.client.Minecraft;
import net.raphimc.viabedrock.api.model.CartographyState;

/** Initial state precedes OPEN_SCREEN, including an empty table on a ViaProxy connection. */
public final class BedrockCartographyContext {
    private static CartographyState pending;

    private BedrockCartographyContext() {}

    public static void accept(final CartographyState state) {
        final var current = Minecraft.getInstance().gui.screen();
        final var screen = current instanceof BedrockNativeContainerScreen nativeScreen ? nativeScreen.cartography() : current;
        if (screen instanceof BedrockCartographyScreen cartography
            && cartography.getMenu().containerId == state.windowId()) {
            cartography.accept(state);
        } else {
            pending = state;
        }
    }

    public static CartographyState take(final int windowId) {
        final CartographyState state = pending;
        pending = null;
        return state != null && state.windowId() == windowId ? state : null;
    }

    public static void clear() {
        pending = null;
    }
}
