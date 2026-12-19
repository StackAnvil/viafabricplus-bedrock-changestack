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

package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.settings.base.OptionalPayload;
import com.viaversion.viafabricplus.bedrock.settings.base.FeelFeature;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockInventorySounds;
import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockUiContext;
import com.viaversion.viaversion.util.GsonUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryAction;
import net.raphimc.viabedrock.api.model.NativeBundleAction;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.PlayerInventoryUi;
import net.raphimc.viabedrock.protocol.model.InventoryOptions;

/** Direct and proxy routes use the same typed snapshots and exact installed-screen owner. */
final class BedrockNativePlayerInventory {
    private static ClientPacketListener owner;
    private static AbstractContainerMenu menu;
    private static NativePlayerPresentation presentation;
    private static String retainedQuery;
    private static AbstractContainerMenu retiredMenu;
    private static long retiredOpening;
    private static long retiredGeneration;
    private static int warmedGeneration;
    private static final NativeWorkbenchWait<AbstractContainerMenu> WORKBENCH = new NativeWorkbenchWait<>(20);

    private BedrockNativePlayerInventory() {}

    static void register() {
        OptionalPayload.register(NativePlayerInventoryPayload.TYPE, NativePlayerInventoryPayload.CODEC,
                NativePlayerInventoryPayload.class, FeelFeature.NATIVE_INVENTORY_SCREENS::enabled);
        OptionalPayload.register(NativePlayerInventoryResultPayload.TYPE, NativePlayerInventoryResultPayload.CODEC,
                NativePlayerInventoryResultPayload.class, FeelFeature.NATIVE_INVENTORY_SCREENS::enabled);
        OptionalPayload.register(NativeBundleResultPayload.TYPE, NativeBundleResultPayload.CODEC,
                NativeBundleResultPayload.class, FeelFeature.NATIVE_INVENTORY_SCREENS::enabled);
        PayloadTypeRegistry.serverboundPlay().register(NativePlayerInventoryActionPayload.TYPE, NativePlayerInventoryActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(NativePlayerInventoryActionPayload.AUTO_DESTROY_TYPE, NativePlayerInventoryActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(NativeBundleActionPayload.TYPE, NativeBundleActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(NativeBundleActionPayload.SELECTION_TYPE, NativeBundleActionPayload.SELECTION_CODEC);
        FeelFeature.NATIVE_INVENTORY_SCREENS.onInit((listener, client) -> {
            clear();
            owner = listener;
            ClientPlayNetworking.registerReceiver(NativePlayerInventoryPayload.TYPE,
                    (payload, context) -> client.execute(() -> accept(listener, payload.message())));
            ClientPlayNetworking.registerReceiver(NativePlayerInventoryResultPayload.TYPE, (payload, context) -> client.execute(() -> {
                if (current(listener, menu) && presentation != null && presentation.result(payload.result())) presentation.flush(BedrockNativePlayerInventory::send);
            }));
            ClientPlayNetworking.registerReceiver(NativeBundleResultPayload.TYPE, (payload, context) -> client.execute(() -> {
                if (current(listener, menu) && presentation != null && presentation.result(payload.result(), BedrockInventorySounds::play))
                    presentation.flush(BedrockNativePlayerInventory::send);
            }));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> { if (owner == listener) clear(); });
        ClientTickEvents.END_CLIENT_TICK.register(BedrockNativePlayerInventory::present);
        ClientTickEvents.END_CLIENT_TICK.register(BedrockNativePlayerInventory::warm);
    }

    /**
     * Builds and discards one empty inventory presentation behind the join loading screen. The first real open
     * otherwise pays for loading the presentation classes and resolving the authored inventory scene while a frame
     * waits; native Bedrock shows no stall there. The scene sends nothing to the server and never becomes current.
     */
    private static void warm(final Minecraft client) {
        if (!(client.gui.screen() instanceof LevelLoadingScreen) || client.player == null || owner == null
                || client.getConnection() != owner || !BedrockNativeContainers.enabled()) return;
        final int generation = BedrockUiContext.generation();
        if (generation == 0 || generation == warmedGeneration || BedrockUiContext.program(generation) == null) return;
        warmedGeneration = generation;
        // The screen is never installed and owns its menu only while it prepares, so no input can reach it.
        final AtomicBoolean preparing = new AtomicBoolean(true);
        BedrockNativeContainerScreen screen = null;
        NativePlayerPresentation warmup = null;
        try {
            final var state = new PlayerInventoryUi.State(false, false, 2, 2, 5, 2, true, "", "Recipes", "Crafting",
                    List.of(0, 0, 0, 0), List.of(), "", -1);
            final var message = new NativePlayerInventoryMessage(generation, client.player.inventoryMenu.containerId, 1, 0, 1,
                    GsonUtil.getGson().toJson(state), Map.of());
            warmup = new NativePlayerPresentation(message, Map.of(), Map.of(), System::nanoTime);
            final var ordinary = new InventoryScreen(client.player);
            screen = new BedrockNativeContainerScreen(owner, ordinary, client.player.getInventory(), ordinary.getTitle(), warmup,
                    false, 1, System::nanoTime, preparing::get);
            screen.prepare(client.font, screen.nativeViewport().width(), screen.nativeViewport().height());
        } catch (final RuntimeException unsupported) {
            ViaFabricPlusBedrock.impl().logger().debug("Native player inventory warm-up failed", unsupported);
        } finally {
            preparing.set(false);
            if (warmup != null) warmup.retire();
            if (screen != null) screen.discard();
        }
    }

    private static void clear() {
        if (presentation != null) presentation.retire();
        presentation = null;
        retainedQuery = null;
        menu = null;
        owner = null;
        retiredMenu = null;
        retiredOpening = retiredGeneration = 0;
    }

    private static boolean current(final ClientPacketListener listener, final AbstractContainerMenu expected) {
        final var client = Minecraft.getInstance();
        if (owner != listener || listener == null || client.getConnection() != listener || !listener.getConnection().isConnected()
                || client.player == null || expected == null || menu != expected || !ClientPlayNetworking.canSend(NativePlayerInventoryActionPayload.TYPE)) return false;
        if (presentation != null && !presentation.state().workbench())
            return expected == client.player.inventoryMenu && BedrockPlayerInventory.opening(listener, expected) == presentation.message().opening();
        return client.player.containerMenu == expected;
    }

    private static void accept(final ClientPacketListener listener, final NativePlayerInventoryMessage message) {
        if (!BedrockNativeContainers.enabled()) return;
        final var client = Minecraft.getInstance();
        if (owner != listener || client.getConnection() != listener || client.player == null) return;
        final var candidate = client.gui.screen() == null ? BedrockPlayerInventory.pendingScreen(listener) : client.gui.screen();
        if (!(candidate instanceof AbstractContainerScreen<?> displayed)) return;
        final var expected = message.state().workbench() ? client.player.containerMenu : client.player.inventoryMenu;
        if (message.menuId() != expected.containerId || expected.slots.size() != 46
                || message.state().workbench() && (!(expected instanceof CraftingMenu) || displayed.getMenu() != expected)
                || !message.state().workbench() && (BedrockPlayerInventory.opening(listener, expected) != message.opening()
                    || displayed.getMenu() != expected && !(displayed instanceof CreativeModeInventoryScreen))) return;
        if (expected == retiredMenu && message.opening() == retiredOpening
                && (retiredOpening != 0 || message.generation() == retiredGeneration)) return;
        try {
            final Map<Integer, ItemStack> previews = new HashMap<>();
            message.items().forEach((id, item) -> previews.put(id, BedrockCreativeCatalog.toNative(item, client.player.registryAccess())));
            final Map<Integer, ItemStack> craftingPreview = new HashMap<>();
            message.craftingPreview().forEach((slot, item) -> craftingPreview.put(slot, BedrockCreativeCatalog.toNative(item, client.player.registryAccess())));
            if (menu == expected && presentation != null && presentation.message().opening() == message.opening()
                    && (presentation.message().generation() == 0 || presentation.message().generation() == message.generation())) {
                presentation.update(message, previews, craftingPreview);
            } else {
                if (presentation != null) presentation.retire();
                menu = expected;
                presentation = new NativePlayerPresentation(message, previews, craftingPreview, System::nanoTime);
                if (retainedQuery != null) presentation.query(retainedQuery, BedrockNativePlayerInventory::send);
            }
        } catch (final RuntimeException unsupported) {
            ViaFabricPlusBedrock.impl().logger().warn("Unsupported native player inventory presentation", unsupported);
        }
    }

    /** Whether an ordinary crafting screen should stay undrawn while its authored workbench presentation is due. */
    static boolean awaitingWorkbench(final AbstractContainerScreen<?> ordinary, final long now) {
        final var client = Minecraft.getInstance();
        return ordinary.getMenu() instanceof CraftingMenu && owner != null && client.getConnection() == owner
                && ClientPlayNetworking.canSend(NativePlayerInventoryActionPayload.TYPE)
                && WORKBENCH.hides(ordinary.getMenu(), now);
    }

    /** Replaces the installed ordinary screen with the current presentation; runs every tick and on deferred admission. */
    static void present(final Minecraft client) {
        final var active = presentation;
        if (active == null || !BedrockNativeContainers.enabled()) return;
        if (!current(owner, menu) || active.expired()) {
            retire(active);
            return;
        }
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> displayed)) return;
        if (displayed instanceof BedrockNativeContainerScreen nativeScreen && nativeScreen.presents(active)) return;
        AbstractContainerScreen<?> ordinary = displayed instanceof BedrockNativeContainerScreen nativeScreen ? nativeScreen.original() : displayed;
        if (!active.state().workbench() && displayed instanceof CreativeModeInventoryScreen) {
            ordinary = new InventoryScreen(client.player);
            client.player.containerMenu = menu;
        }
        if (ordinary.getMenu() != menu || client.player.containerMenu != menu) return;
        final var expectedMenu = menu;
        final var expectedOwner = owner;
        final var screen = new BedrockNativeContainerScreen(owner, ordinary, client.player.getInventory(), ordinary.getTitle(), active,
                false, active.message().revision(), System::nanoTime,
                () -> current(expectedOwner, expectedMenu) && presentation == active);
        try {
            screen.prepare(client.font, screen.nativeViewport().width(), screen.nativeViewport().height());
            BedrockNativeContainers.replace(screen);
        } catch (final RuntimeException unsupported) {
            retire(active);
            BedrockNativeContainers.failedPresentation(screen, unsupported);
        }
    }

    static boolean autoDestroyAvailable(final ClientPacketListener listener, final AbstractContainerMenu expected) {
        return current(listener, expected) && presentation != null && ClientPlayNetworking.canSend(NativePlayerInventoryActionPayload.AUTO_DESTROY_TYPE);
    }

    static boolean action(final ClientPacketListener listener, final AbstractContainerMenu expected, final int target, final NativePlayerInventoryAction.Kind kind) {
        return current(listener, expected) && presentation != null
                && (kind != NativePlayerInventoryAction.Kind.AUTO_DESTROY || ClientPlayNetworking.canSend(NativePlayerInventoryActionPayload.AUTO_DESTROY_TYPE))
                && presentation.send(kind, target, "", null, BedrockNativePlayerInventory::send);
    }

    static boolean bundlesAvailable(final ClientPacketListener listener, final AbstractContainerMenu expected) {
        return current(listener, expected) && presentation != null && ClientPlayNetworking.canSend(NativeBundleActionPayload.TYPE);
    }

    static boolean bundleSelectionAvailable(final ClientPacketListener listener, final AbstractContainerMenu expected) {
        return current(listener, expected) && presentation != null && ClientPlayNetworking.canSend(NativeBundleActionPayload.SELECTION_TYPE);
    }

    static boolean bundle(final ClientPacketListener listener, final AbstractContainerMenu expected, final NativeInventorySourceState.Source source,
                          final NativeBundleAction.Kind kind, final int tooltipMode) {
        return bundle(listener, expected, source, kind, tooltipMode, -1);
    }

    static boolean bundle(final ClientPacketListener listener, final AbstractContainerMenu expected, final NativeInventorySourceState.Source source,
                          final NativeBundleAction.Kind kind, final int tooltipMode, final int selectedCell) {
        return (selectedCell >= 0 ? bundleSelectionAvailable(listener, expected) : bundlesAvailable(listener, expected))
                && presentation.bundle(source.collection(), source.index(), kind, tooltipMode, selectedCell,
                    action -> ClientPlayNetworking.send(new NativeBundleActionPayload(action)));
    }

    static boolean preferences(final ClientPacketListener listener, final AbstractContainerMenu expected, final InventoryOptions options) {
        return current(listener, expected) && presentation != null
                && presentation.send(NativePlayerInventoryAction.Kind.PREFERENCES, -1, "", options, BedrockNativePlayerInventory::send);
    }

    static void query(final ClientPacketListener listener, final AbstractContainerMenu expected, final String value) {
        if (current(listener, expected) && presentation != null) {
            // Local edits outlive a closed menu even when its last command has no reply yet.
            retainedQuery = value;
            presentation.query(value, BedrockNativePlayerInventory::send);
        }
    }

    static void retire(final NativePlayerPresentation candidate) {
        candidate.retire();
        if (presentation == candidate) {
            retiredMenu = menu;
            retiredOpening = candidate.message().opening();
            retiredGeneration = candidate.message().generation();
            presentation = null;
        }
    }

    private static void send(final NativePlayerInventoryAction action) { ClientPlayNetworking.send(new NativePlayerInventoryActionPayload(action)); }
}
