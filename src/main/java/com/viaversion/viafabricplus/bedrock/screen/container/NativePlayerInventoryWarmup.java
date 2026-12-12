/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockUiContext;
import com.viaversion.viaversion.util.GsonUtil;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.PlayerInventoryUi;

/**
 * Presents the player inventory once, hidden, while the level loads. Native opens its inventory without a stall. Our
 * first opening ran the JSON UI resolve, scene parse and layout code for the first time on the client thread and took
 * three to four times as long as later openings. A hidden opening on a worker thread did not remove that, but one
 * real opening on the client thread did, so the first opening happens here, behind the loading screen.
 */
final class NativePlayerInventoryWarmup {
    // A recipe book layout with no cells: the authored host, grids and tabs, without any server state.
    private static final PlayerInventoryUi.State STATE = new PlayerInventoryUi.State(false, false, 2, 2, 4, 2, false, "",
            "", "", List.of(0, 0, 0, 0), List.of(), "", -1);
    private static int warmed;

    private NativePlayerInventoryWarmup() {}

    static void tick(final Minecraft client) {
        if (!(client.gui.screen() instanceof LevelLoadingScreen) || client.player == null || client.getConnection() == null
                || !BedrockNativeContainers.enabled()) return;
        final int generation = BedrockUiContext.currentGeneration();
        if (generation == 0 || generation == warmed) return;
        warmed = generation;
        BedrockNativeContainerScreen screen = null;
        try {
            final var message = new NativePlayerInventoryMessage(generation, client.player.inventoryMenu.containerId, 1, 0, 1,
                    GsonUtil.getGson().toJson(STATE), Map.of());
            final var presentation = new NativePlayerPresentation(message, Map.of(), Map.of(), System::nanoTime);
            final var ordinary = new InventoryScreen(client.player);
            // Current only while it prepares, which sends nothing; afterwards the hidden screen owns no menu.
            final boolean[] preparing = {true};
            screen = new BedrockNativeContainerScreen(client.getConnection(), ordinary, client.player.getInventory(),
                    ordinary.getTitle(), presentation, false, 1, System::nanoTime, () -> preparing[0]);
            try {
                screen.prepare(client.font, screen.nativeViewport().width(), screen.nativeViewport().height());
            } finally {
                preparing[0] = false;
            }
            presentation.retire();
        } catch (final RuntimeException | LinkageError unsupported) {
            ViaFabricPlusBedrock.impl().logger().debug("Skipped the hidden native inventory opening", unsupported);
        } finally {
            if (screen != null) screen.discard();
        }
    }
}
