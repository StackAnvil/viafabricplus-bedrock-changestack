/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPresentation;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.raphimc.viabedrock.api.resourcepack.ui.ContainerUi;

import org.junit.jupiter.api.Test;

import java.util.List;

final class BedrockNativeContainerScreenTest {
    @Test
    void bindsGeometryToActualSlotsAndRetainsVanillaDispatchAuthority() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = ChestMenu.threeRows(7, inventory);
        player.containerMenu = menu;
        final var connection = mock(Connection.class);
        when(connection.isConnected()).thenReturn(true);
        final var listener = mock(ClientPacketListener.class);
        when(listener.getConnection()).thenReturn(connection);
        final var game = mock(Minecraft.class);
        game.player = player;
        game.gameMode = mock(MultiPlayerGameMode.class);
        when(game.getConnection()).thenReturn(listener);
        final var sessionField = BedrockNativeContainers.class.getDeclaredField("PRESENTATIONS");
        sessionField.setAccessible(true);
        @SuppressWarnings("unchecked")
        final var session =
                (NativeContainerPresentationController<Connection, ChestMenu, ?>)
                        sessionField.get(null);
        session.clear();
        assertTrue(session.claim(connection, menu, 7, 7, 1));
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var screen =
                    new BedrockNativeContainerScreen(
                            connection,
                            menu,
                            inventory,
                            Component.empty(),
                            program(),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            false,
                            1);
            screen.prepare(mock(Font.class), 640, 320);
            final var clock = new java.util.concurrent.atomic.AtomicLong();
            final var animated = new BedrockNativeContainerScreen(connection, menu, inventory, Component.empty(),
                program(null, true), ContainerUi.Kind.CHEST_3_ROWS, false, 1, clock::get);
            animated.prepare(mock(Font.class), 640, 320);
            final var refresh = BedrockNativeContainerScreen.class.getDeclaredMethod("refresh");
            refresh.setAccessible(true);
            clock.set(500_000_000);
            refresh.invoke(animated);
            assertSame(menu.slots.getFirst(), animated.nativeHoveredSlot(155, 55));
            final var updatedStack = mock(net.minecraft.world.item.ItemStack.class);
            when(updatedStack.getCount()).thenReturn(2);
            when(updatedStack.copy()).thenReturn(updatedStack);
            menu.slots.getFirst().set(updatedStack);
            clock.set(750_000_000);
            refresh.invoke(animated);
            assertSame(menu.slots.getFirst(), animated.nativeHoveredSlot(180, 55));
            assertNull(animated.nativeHoveredSlot(155, 55));
            assertSame(menu, animated.getMenu());
            animated.discard();
            menu.slots.getFirst().set(net.minecraft.world.item.ItemStack.EMPTY);

            final var unsupported =
                    new BedrockNativeContainerScreen(
                            connection,
                            menu,
                            inventory,
                            Component.empty(),
                            program(false),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            false,
                            1);
            assertThrows(IllegalArgumentException.class, () -> unsupported.prepare(mock(Font.class), 640, 320));
            final var hiddenUnsupported =
                    new BedrockNativeContainerScreen(
                            connection,
                            menu,
                            inventory,
                            Component.empty(),
                            program(true),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            false,
                            1);
            assertDoesNotThrow(() -> hiddenUnsupported.prepare(mock(Font.class), 640, 320));
            final var minecraft = Screen.class.getDeclaredField("minecraft");
            minecraft.setAccessible(true);
            minecraft.set(screen, game);
            final var geometry = BedrockNativeContainerScreen.class.getDeclaredField("geometry");
            geometry.setAccessible(true);
            geometry.set(screen, new NativeContainerGeometry(List.of(slot(4, 210, 90)), menu.slots.size()));
            assertSame(menu.slots.get(4), screen.nativeHoveredSlot(210, 90));
            assertTrue(screen.nativeIsHovering(menu.slots.get(4), 227.5, 107.5));
            assertNull(screen.nativeHoveredSlot(menu.slots.get(4).x, menu.slots.get(4).y));
            final var dispatch =
                    net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class
                            .getDeclaredMethod(
                                    "slotClicked",
                                    Slot.class,
                                    int.class,
                                    int.class,
                                    ContainerInput.class);
            dispatch.setAccessible(true);
            for (final var input : List.of(ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.QUICK_CRAFT)) {
                dispatch.invoke(screen, menu.slots.get(4), 999, 0, input);
                verify(game.gameMode).handleContainerInput(7, 4, 0, input, player);
            }
            assertSame(menu, screen.getMenu());
            final var replacement = ChestMenu.threeRows(7, inventory);
            player.containerMenu = replacement;
            assertNull(screen.nativeHoveredSlot(210, 90));
            assertFalse(screen.nativeIsHovering(menu.slots.get(4), 210, 90));
            assertSame(menu, screen.getMenu());
            assertSame(replacement, player.containerMenu);
        } finally { session.clear(); }
    }

    @Test
    void presentationReplacementNeverLeaksItsSameMenuRemovalGuard() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = ChestMenu.threeRows(7, inventory);
        final var foreign = ChestMenu.threeRows(7, inventory);
        player.containerMenu = menu;
        final var game = mock(Minecraft.class);
        game.player = player;
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var screen = new net.minecraft.client.gui.screens.inventory.ContainerScreen(menu, inventory, Component.empty());
            doAnswer(invocation -> {
                assertTrue(BedrockNativeContainers.replacing(menu));
                assertFalse(BedrockNativeContainers.replacing(foreign));
                throw new IllegalStateException("Screen initialization failed");
            }).when(game).setScreenAndShow(screen);
            assertThrows(IllegalStateException.class, () -> BedrockNativeContainers.replace(screen));
            assertFalse(BedrockNativeContainers.replacing(menu));
            player.containerMenu = foreign;
            BedrockNativeContainers.replace(screen);
            verify(game, times(1)).setScreenAndShow(screen);
            assertFalse(BedrockNativeContainers.replacing(foreign));
        }
    }

    @Test
    void installedFailureFallsBackAndRetiresPendingActivationEvenWhenTransportThrows()
            throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        when(player.getInventory()).thenReturn(inventory);
        final var menu = ChestMenu.threeRows(7, inventory);
        player.containerMenu = menu;
        final var game = mock(Minecraft.class);
        game.player = player;
        final var gui = mock(net.minecraft.client.gui.Gui.class);
        final var guiField = Minecraft.class.getField("gui");
        guiField.setAccessible(true);
        guiField.set(game, gui);
        final var connection = mock(Connection.class);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var screen =
                    new BedrockNativeContainerScreen(
                            connection,
                            menu,
                            inventory,
                            Component.empty(),
                            program(),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            true,
                            8);
            final var minecraft = Screen.class.getDeclaredField("minecraft");
            minecraft.setAccessible(true);
            minecraft.set(screen, game);
            final var scope = BedrockNativeContainerScreen.class.getDeclaredField("actionScope");
            scope.setAccessible(true);
            scope.set(
                    screen,
                    new ContainerUi.ActionScope(true, java.util.Set.of(9), java.util.Set.of(9)));
            final var implementation =
                    mock(com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock.class);
            when(implementation.logger()).thenReturn(mock(org.apache.logging.log4j.Logger.class));
            when(gui.screen()).thenReturn(screen);
            final var error = new IllegalStateException("Transport failed after enqueue");
            try (final var containers =
                            mockStatic(BedrockNativeContainers.class, CALLS_REAL_METHODS);
                    final var networking =
                            mockStatic(
                                    net.fabricmc.fabric.api.client.networking.v1
                                            .ClientPlayNetworking.class);
                    final var entrypoint =
                            mockStatic(
                                    com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock
                                            .class)) {
                singleton.when(Minecraft::getInstance).thenReturn(game);
                entrypoint
                        .when(com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock::impl)
                        .thenReturn(implementation);
                containers
                        .when(() -> BedrockNativeContainers.current(connection, menu))
                        .thenReturn(true);
                containers
                        .when(() -> BedrockNativeContainers.replace(any()))
                        .thenAnswer(
                                call -> {
                                    assertSame(
                                            menu,
                                            ((net.minecraft.client.gui.screens.inventory
                                                                    .ContainerScreen)
                                                            call.getArgument(0))
                                                    .getMenu());
                                    return null;
                                });
                networking
                        .when(
                                () ->
                                        net.fabricmc.fabric.api.client.networking.v1
                                                .ClientPlayNetworking.send(any()))
                        .thenThrow(error);
                assertThrows(IllegalStateException.class, screen::activate);
                BedrockNativeContainers.failedPresentation(screen, error);
                containers.verify(() -> BedrockNativeContainers.replace(any()), times(1));
                final var pending =
                        BedrockNativeContainerScreen.class.getDeclaredField("activationPending");
                pending.setAccessible(true);
                assertFalse(pending.getBoolean(screen));
                networking.verify(
                        () ->
                                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
                                        .send(any()),
                        times(2));
                screen.activationResult(
                        connection,
                        new net.raphimc.viabedrock.api.model.NativeContainerStatus(7, 8, true));
                final var active = BedrockNativeContainerScreen.class.getDeclaredField("activated");
                active.setAccessible(true);
                assertFalse(active.getBoolean(screen));
            }
        }
    }

    @Test
    void visibleRequiredRendererGateRejectsUnknownButKeepsHiddenIdentity() {
        final var properties = new JsonObject();
        properties.addProperty("renderer", "unsupported_renderer");
        properties.addProperty("visible", false);
        final var node =
                new NativeUiScene.Node(
                        "flight", "custom", properties, List.of(), Integer.MIN_VALUE);
        NativeUiScene.validateVisibleControls(node, BedrockNativeContainerScreen.RENDERERS);
        properties.addProperty("visible", true);
        assertThrows(IllegalArgumentException.class, () -> NativeUiScene.validateVisibleControls(node, BedrockNativeContainerScreen.RENDERERS));
    }

    private static ContainerUi program() { return program(null); }

    private static ContainerUi program(final Boolean hiddenUnsupported) { return program(hiddenUnsupported, false); }

    private static ContainerUi program(final Boolean hiddenUnsupported, final boolean animated) {
        final var definitions = new com.viaversion.viaversion.libs.gson.JsonObject();
        final var root =
                com.viaversion.viaversion.libs.gson.JsonParser.parseString(
                                "{\"type\":\"panel\",\"size\":[640,320],\"controls\":[]}")
                        .getAsJsonObject();
        if (animated) {
            final var animation = com.viaversion.viaversion.libs.gson.JsonParser.parseString("""
                {"anim_type":"offset","from":[0,0],"to":[100,0],"duration":1,"play_event":"screen.entrance_push"}
                """).getAsJsonObject();
            final var animationDefinition = new com.viaversion.viaversion.libs.gson.JsonObject();
            animationDefinition.addProperty("parent", "");
            animationDefinition.add("value", animation);
            definitions.add("chest.move", animationDefinition);
            final var animations = new com.viaversion.viaversion.libs.gson.JsonArray();
            animations.add("@chest.move");
            root.add("anims", animations);
        }
        final var cell =
                com.viaversion.viaversion.libs.gson.JsonParser.parseString(
                                """
                                {"type":"button","size":[18,18],"button_mappings":[{"from_button_id":"button.menu_select","to_button_id":"button.container_take_all_place_all","mapping_type":"pressed"}]}
                                """)
                        .getAsJsonObject();
        final var cellDefinition = new com.viaversion.viaversion.libs.gson.JsonObject();
        cellDefinition.addProperty("parent", "");
        cellDefinition.add("value", cell);
        definitions.add("chest.cell", cellDefinition);
        for (final String collection :
                List.of("container_items", "inventory_items", "hotbar_items")) {
            final var grid =
                    com.viaversion.viaversion.libs.gson.JsonParser.parseString(
                                    """
                                    {"type":"grid","size":[162,54],"grid_dimensions":[9,3],"grid_item_template":"chest.cell","anchor_from":"top_left","anchor_to":"top_left"}
                                    """)
                            .getAsJsonObject();
            grid.addProperty("collection_name", collection);
            final var offset = new com.viaversion.viaversion.libs.gson.JsonArray();
            offset.add(100);
            offset.add(
                    collection.equals("container_items")
                            ? 50
                            : collection.equals("inventory_items") ? 104 : 158);
            grid.add("offset", offset);
            final var control = new com.viaversion.viaversion.libs.gson.JsonObject();
            control.add(collection, grid);
            root.getAsJsonArray("controls").add(control);
        }
        if (hiddenUnsupported != null) {
            final var button =
                    com.viaversion.viaversion.libs.gson.JsonParser.parseString(
                                    """
                                    {"type":"button","size":[18,18],"button_mappings":[{"from_button_id":"button.menu_select","to_button_id":"button.unhandled_action","mapping_type":"pressed"}]}
                                    """)
                            .getAsJsonObject();
            button.addProperty("visible", !hiddenUnsupported);
            final var extra = new com.viaversion.viaversion.libs.gson.JsonObject();
            extra.add("additional_control", button);
            root.getAsJsonArray("controls").add(extra);
        }
        final var definition = new com.viaversion.viaversion.libs.gson.JsonObject();
        definition.addProperty("parent", "");
        definition.add("value", root);
        definitions.add("chest.panel", definition);
        final var host = new com.viaversion.viaversion.libs.gson.JsonObject();
        host.addProperty("parent", "");
        final var hostValue = new com.viaversion.viaversion.libs.gson.JsonObject();
        hostValue.addProperty("$screen_content", "chest.panel");
        host.add("value", hostValue);
        definitions.add("chest.small_chest_screen", host);
        definitions.add("chest.small_chest_panel", definition);
        final var program = new com.viaversion.viaversion.libs.gson.JsonObject();
        program.add("definitions", definitions);
        return ContainerUi.fromProgram(program);
    }

    private static NativeUiPresentation.Draw slot(final int index, final float x, final float y) {
        final var properties = new JsonObject();
        properties.addProperty("inventory_slot", index);
        properties.add("inventory_actions", new JsonArray());
        final var node =
                new NativeUiScene.Node("slot", "button", properties, List.of(), Integer.MIN_VALUE);
        final var rect = new NativeUiLayout.Rect(x, y, 18, 18);
        return new NativeUiPresentation.Draw(new NativeUiLayout.Box(node, rect, rect, new NativeUiLayout.Size(18, 18), rect, 0, List.of()), 1, 1, true);
    }
}
