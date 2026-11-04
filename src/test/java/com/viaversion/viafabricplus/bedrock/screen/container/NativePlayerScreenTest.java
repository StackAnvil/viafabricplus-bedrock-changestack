/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.mojang.blaze3d.platform.InputConstants;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPresentation;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiRenderer;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiFocus;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiCollectionWindow;
import com.viaversion.viaversion.util.GsonUtil;
import com.viaversion.viaversion.api.minecraft.data.StructuredDataContainer;
import com.viaversion.viaversion.api.minecraft.item.StructuredItem;
import com.viaversion.viaversion.api.minecraft.item.Item;
import java.util.List;
import java.util.Set;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.InputType;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryMessage;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryAction;
import net.raphimc.viabedrock.api.model.NativeItemStorageData;
import net.raphimc.viabedrock.api.resourcepack.ui.PlayerInventoryUi;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import net.raphimc.viabedrock.protocol.model.InventoryOptions;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NativePlayerScreenTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        NativePlayerPresentationTest.bootstrap();
    }

    @Test
    @SuppressWarnings("unchecked")
    void countControlsReadGhostsBeforeTheItemDrawWhileRealItemsAndDraggingKeepPrecedence() throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var ordinary = mock(AbstractContainerScreen.class);
        when(ordinary.getMenu()).thenReturn(menu);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var screen = new BedrockNativeContainerScreen(mock(ClientPacketListener.class), ordinary, inventory,
                    Component.empty(), mock(NativePlayerPresentation.class), false, 1, () -> 0, () -> true);
            final var ghost = new ItemStack(Items.IRON_INGOT, 4);
            set(BedrockNativeContainerScreen.class, screen, "craftingPreview", Map.of(0, ghost));
            final var renderer = mock(NativeUiRenderer.class);
            when(renderer.styled(any(), any(Component.class))).thenAnswer(call -> call.getArgument(1));
            set(BedrockNativeContainerScreen.class, screen, "renderer", renderer);
            final var properties = new JsonObject();
            properties.addProperty("inventory_slot", 0);
            final var node = new NativeUiScene.Node("count", "label", properties, List.of(), Integer.MIN_VALUE);
            final var bounds = new NativeUiLayout.Rect(0, 0, 16, 16);
            final var box = new NativeUiLayout.Box(node, bounds, bounds, new NativeUiLayout.Size(16, 16), bounds, 0, List.of());
            final var graphics = mock(GuiGraphicsExtractor.class);
            final var count = BedrockNativeContainerScreen.class.getDeclaredMethod("count", GuiGraphicsExtractor.class, NativeUiLayout.Box.class, float.class);
            count.setAccessible(true);
            count.invoke(screen, graphics, box, 1F);
            verify(renderer).label(eq(graphics), eq(box), eq(1F), argThat(text -> text.getString().equals("4")));
            menu.getSlot(0).set(new ItemStack(Items.IRON_INGOT, 2));
            count.invoke(screen, graphics, box, 1F);
            verify(renderer).label(eq(graphics), eq(box), eq(1F), argThat(text -> text.getString().equals("2")));
            menu.getSlot(0).set(ItemStack.EMPTY);
            set(AbstractContainerScreen.class, screen, "isQuickCrafting", true);
            final var quickCraftSlots = AbstractContainerScreen.class.getDeclaredField("quickCraftSlots");
            quickCraftSlots.setAccessible(true);
            ((Set<Slot>) quickCraftSlots.get(screen)).add(menu.getSlot(0));
            clearInvocations(renderer);
            count.invoke(screen, graphics, box, 1F);
            verifyNoInteractions(renderer);
            assertEquals(4, ghost.getCount());
            assertTrue(menu.getSlot(0).getItem().isEmpty());
        }
    }

    private static IntStream catalogButtons() {
        return IntStream.of(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOUSE_BUTTON_RIGHT);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void searchKeepsSelectionAndInputAdmissionAcrossScreenRebuilds(final boolean creative) throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var ordinary = mock(AbstractContainerScreen.class);
        final var options = mock(Options.class);
        final var font = mock(Font.class);
        final var clock = new AtomicLong();
        when(game.getLastInputType()).thenReturn(InputType.KEYBOARD_ARROW);
        when(game.getNarrator()).thenReturn(mock(GameNarrator.class));
        set(Minecraft.class, game, "gameMode", mock(MultiPlayerGameMode.class));
        when(ordinary.getMenu()).thenReturn(menu);
        when(owner.getConnection()).thenReturn(mock(Connection.class));
        for (final String name : List.of("keyPickItem", "keyDrop", "keyInventory"))
            set(Options.class, options, name, mock(KeyMapping.class));
        set(Minecraft.class, game, "options", options);
        set(Minecraft.class, game, "gui", mock(Gui.class));
        when(options.keyInventory.matches(any(KeyEvent.class))).thenAnswer(call -> ((KeyEvent) call.getArgument(0)).key() == InputConstants.KEY_E);
        when(font.getSplitter()).thenReturn(new StringSplitter((c, style) -> 6));
        when(font.plainSubstrByWidth(anyString(), anyInt())).thenAnswer(call -> call.getArgument(0));
        when(font.plainSubstrByWidth(anyString(), anyInt(), anyBoolean())).thenAnswer(call -> call.getArgument(0));
        when(font.width(anyString())).thenAnswer(call -> ((String) call.getArgument(0)).length() * 6);
        try (final var singleton = mockStatic(Minecraft.class);
             final var network = mockStatic(BedrockNativePlayerInventory.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            network.when(() -> BedrockNativePlayerInventory.action(any(), any(), anyInt(), any())).thenReturn(true);
            final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
            final var cell = new PlayerInventoryUi.Cell(0, 10, -1, 0, 0, 1, false, false, "", Map.of());
            final var state = new PlayerInventoryUi.State(false, creative, 2, 2, 5, 2, false, "", "All", "Crafting",
                    List.of(1, 0, 0, 0), List.of(cell), "", -1);
            final var source = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                    GsonUtil.getGson().toJson(state), Map.of(0, new StructuredItem(320, 1, new StructuredDataContainer())));
            final var presentation = new NativePlayerPresentation(source, Map.of(0, new ItemStack(Items.IRON_INGOT)), Map.of(), clock::get);
            final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(), presentation,
                    false, 1, clock::get, () -> true);
            set(Screen.class, screen, "minecraft", game);
            set(Screen.class, screen, "font", font);
            network.when(() -> BedrockNativePlayerInventory.query(eq(owner), eq(menu), anyString())).thenAnswer(call -> {
                presentation.query(call.getArgument(2), _ -> {});
                return null;
            });
            try {
                screen.init(640, 360);
                clock.set(1_000_000_000);
                screen.resize(640, 360);
                assertNull(screen.getFocused());
                assertFalse(screen.charTyped(new CharacterEvent('z')));
                final var click = pointer(screen, draw -> draw.box().node().type().equals("edit_box"));
                assertTrue(screen.mouseClicked(click, false));
                screen.mouseReleased(click);
                final var editor = assertInstanceOf(EditBox.class, screen.getFocused());
                assertTrue(screen.charTyped(new CharacterEvent('a')));
                assertTrue(screen.charTyped(new CharacterEvent('b')));
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_A, 'a', InputConstants.MOD_CONTROL)));
                screen.resize(512, 384);
                screen.resize(512, 300);
                assertSame(editor, screen.getFocused());
                assertEquals(1, screen.children().stream().filter(child -> child == editor).count());
                assertTrue(screen.charTyped(new CharacterEvent('r')));
                network.verify(() -> BedrockNativePlayerInventory.query(owner, menu, "r"));
                assertEquals("r", editor.getValue());
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
                assertNull(screen.getFocused());
                screen.resize(640, 360);
                assertNull(screen.getFocused());
                assertFalse(screen.closing());
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
                assertTrue(screen.closing());
                network.clearInvocations();
                assertTrue(screen.charTyped(new CharacterEvent('z')));
                network.verifyNoInteractions();
            } finally { screen.discard(); }
        }
    }

    @Test
    void searchResumesAfterBlurButStopsAtAnotherControlAndAtClose() throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var ordinary = mock(AbstractContainerScreen.class);
        final var options = mock(Options.class);
        final var font = mock(Font.class);
        final var clock = new AtomicLong();
        set(Minecraft.class, game, "gameMode", mock(MultiPlayerGameMode.class));
        when(ordinary.getMenu()).thenReturn(menu);
        when(owner.getConnection()).thenReturn(mock(Connection.class));
        for (final String name : List.of("keyPickItem", "keyDrop", "keyInventory"))
            set(Options.class, options, name, mock(KeyMapping.class));
        set(Minecraft.class, game, "options", options);
        set(Minecraft.class, game, "gui", mock(Gui.class));
        when(options.keyInventory.matches(any(KeyEvent.class))).thenAnswer(call -> ((KeyEvent) call.getArgument(0)).key() == InputConstants.KEY_E);
        when(font.getSplitter()).thenReturn(new StringSplitter((c, style) -> 6));
        when(font.plainSubstrByWidth(anyString(), anyInt())).thenAnswer(call -> call.getArgument(0));
        when(font.plainSubstrByWidth(anyString(), anyInt(), anyBoolean())).thenAnswer(call -> call.getArgument(0));
        when(font.width(anyString())).thenAnswer(call -> ((String) call.getArgument(0)).length() * 6);
        try (final var singleton = mockStatic(Minecraft.class);
             final var network = mockStatic(BedrockNativePlayerInventory.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            network.when(() -> BedrockNativePlayerInventory.action(any(), any(), anyInt(), any())).thenReturn(true);
            final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
            final var cell = new PlayerInventoryUi.Cell(0, 10, -1, 0, 0, 1, false, false, "", Map.of());
            final var state = new PlayerInventoryUi.State(false, true, 2, 2, 5, 2, false, "", "All", "Crafting",
                    List.of(1, 0, 0, 0), List.of(cell), "", -1);
            final var source = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                    GsonUtil.getGson().toJson(state), Map.of(0, new StructuredItem(320, 1, new StructuredDataContainer())));
            final var presentation = new NativePlayerPresentation(source, Map.of(0, new ItemStack(Items.IRON_INGOT)), Map.of(), clock::get);
            final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(), presentation,
                    false, 1, clock::get, () -> true);
            set(Screen.class, screen, "minecraft", game);
            set(Screen.class, screen, "font", font);
            try {
                screen.prepare(font, 640, 360);
                clock.set(1_000_000_000);
                screen.prepare(font, 640, 360);
                var search = pointer(screen, draw -> draw.box().node().type().equals("edit_box"));
                assertTrue(screen.mouseClicked(search, false));
                screen.mouseReleased(search);
                assertTrue(screen.charTyped(new CharacterEvent('a')));
                network.verify(() -> BedrockNativePlayerInventory.query(owner, menu, "a"));
                final var blank = new MouseButtonEvent(0, 0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
                screen.mouseClicked(blank, false);
                screen.mouseReleased(blank);
                assertNull(screen.getFocused());
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_E, 'e', 0)));
                assertTrue(screen.charTyped(new CharacterEvent('e')));
                network.verify(() -> BedrockNativePlayerInventory.query(owner, menu, "ae"));
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 27, 0)));
                assertNull(screen.getFocused());
                assertTrue(screen.charTyped(new CharacterEvent('x')));
                network.verify(() -> BedrockNativePlayerInventory.query(owner, menu, "aex"));
                final var recipe = pointer(screen, draw -> draw.box().node().properties().has("recipe_actions"));
                assertTrue(screen.mouseClicked(recipe, false));
                assertTrue(screen.mouseReleased(recipe));
                assertFalse(screen.charTyped(new CharacterEvent('z')));
                search = pointer(screen, draw -> draw.box().node().type().equals("edit_box"));
                assertTrue(screen.mouseClicked(search, false));
                screen.mouseReleased(search);
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_E, 0, 0)));
                assertTrue(screen.charTyped(new CharacterEvent('e')));
                network.verify(() -> BedrockNativePlayerInventory.query(owner, menu, "aexe"));
                assertFalse(screen.closing());
                verifyNoInteractions(game.gameMode);
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
                assertNull(screen.getFocused());
                assertFalse(screen.closing());
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
                assertTrue(screen.closing());
            } finally { screen.discard(); }
        }
    }

    @ParameterizedTest
    @MethodSource("catalogButtons")
    void shiftCatalogClicksUseBulkAndReleaseTheirOriginalInputAfterShiftChanges(final int button) throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var ordinary = mock(AbstractContainerScreen.class);
        final var options = mock(Options.class);
        final var font = mock(Font.class);
        final var clock = new AtomicLong();
        set(Minecraft.class, game, "gameMode", mock(MultiPlayerGameMode.class));
        when(ordinary.getMenu()).thenReturn(menu);
        when(owner.getConnection()).thenReturn(mock(Connection.class));
        for (final String name : List.of("keyPickItem", "keyDrop", "keyInventory"))
            set(Options.class, options, name, mock(KeyMapping.class));
        set(Minecraft.class, game, "options", options);
        set(Minecraft.class, game, "gui", mock(Gui.class));
        try (final var singleton = mockStatic(Minecraft.class);
             final var network = mockStatic(BedrockNativePlayerInventory.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            network.when(() -> BedrockNativePlayerInventory.action(any(), any(), anyInt(), any())).thenReturn(true);
            final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
            final var cell = new PlayerInventoryUi.Cell(0, 10, -1, 0, 0, 1, false, false, "", Map.of());
            final var state = new PlayerInventoryUi.State(false, true, 2, 2, 5, 2, false, "", "All", "Crafting",
                    List.of(1, 0, 0, 0), List.of(cell), "", -1);
            final var source = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                    GsonUtil.getGson().toJson(state), Map.of(0, new StructuredItem(320, 1, new StructuredDataContainer())));
            final var presentation = new NativePlayerPresentation(source, Map.of(0, new ItemStack(Items.IRON_INGOT)), Map.of(), clock::get);
            final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(), presentation,
                    false, 1, clock::get, () -> true);
            set(Screen.class, screen, "minecraft", game);
            set(Screen.class, screen, "font", font);
            try {
                screen.prepare(font, 640, 360);
                clock.set(1_000_000_000);
                screen.prepare(font, 640, 360);
                final var target = pointer(screen, draw -> draw.box().node().properties().has("recipe_actions"));
                final var pressed = new MouseButtonEvent(target.x(), target.y(), new MouseButtonInfo(button, InputConstants.MOD_SHIFT));
                final var released = new MouseButtonEvent(target.x(), target.y(), new MouseButtonInfo(button, 0));
                for (int click = 0; click < 2; click++) {
                    assertTrue(screen.mouseClicked(pressed, false));
                    assertTrue(screen.mouseReleased(released));
                }
                network.verify(() -> BedrockNativePlayerInventory.action(owner, menu, 0, NativePlayerInventoryAction.Kind.BULK), times(2));
                assertTrue(screen.mouseClicked(released, false));
                assertTrue(screen.mouseReleased(released));
                final var plain = button == InputConstants.MOUSE_BUTTON_LEFT ? NativePlayerInventoryAction.Kind.PRIMARY : NativePlayerInventoryAction.Kind.SECONDARY;
                network.verify(() -> BedrockNativePlayerInventory.action(owner, menu, 0, plain));
                verifyNoInteractions(game.gameMode);
            } finally { screen.discard(); }
        }
    }

    @ParameterizedTest
    @MethodSource("catalogButtons")
    void shiftHotbarClicksDestroyWithoutDispatchingJavaClicksAndReleaseTheirOriginalInput(final int button) throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var ordinary = mock(AbstractContainerScreen.class);
        final var options = mock(Options.class);
        final var font = mock(Font.class);
        final var clock = new AtomicLong();
        set(Minecraft.class, game, "gameMode", mock(MultiPlayerGameMode.class));
        when(ordinary.getMenu()).thenReturn(menu);
        when(owner.getConnection()).thenReturn(mock(Connection.class));
        for (final String name : List.of("keyPickItem", "keyDrop", "keyInventory"))
            set(Options.class, options, name, mock(KeyMapping.class));
        set(Minecraft.class, game, "options", options);
        set(Minecraft.class, game, "gui", mock(Gui.class));
        try (final var singleton = mockStatic(Minecraft.class);
             final var network = mockStatic(BedrockNativePlayerInventory.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            network.when(() -> BedrockNativePlayerInventory.autoDestroyAvailable(owner, menu)).thenReturn(true);
            network.when(() -> BedrockNativePlayerInventory.action(any(), any(), anyInt(), any())).thenReturn(true, false);
            final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
            final var cell = new PlayerInventoryUi.Cell(0, 10, -1, 0, 0, 1, false, false, "", Map.of());
            final var state = new PlayerInventoryUi.State(false, true, 3, 2, 5, 2, false, "", "All", "Crafting",
                    List.of(1, 0, 0, 0), List.of(cell), "", -1);
            final var source = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                    GsonUtil.getGson().toJson(state), Map.of(0, new StructuredItem(320, 1, new StructuredDataContainer())));
            final var presentation = new NativePlayerPresentation(source, Map.of(0, new ItemStack(Items.IRON_INGOT)), Map.of(), clock::get);
            final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(), presentation,
                    false, 1, clock::get, () -> true);
            set(Screen.class, screen, "minecraft", game);
            set(Screen.class, screen, "font", font);
            try {
                screen.prepare(font, 640, 360);
                clock.set(1_000_000_000);
                screen.prepare(font, 640, 360);
                menu.getSlot(36).set(new ItemStack(Items.IRON_INGOT, 64));
                final var held = new ItemStack(Items.IRON_INGOT, 7);
                menu.setCarried(held);
                final var target = pointer(screen, draw -> draw.box().node().properties().has("inventory_slot")
                        && draw.box().node().properties().get("inventory_slot").getAsInt() == 36);
                final var pressed = new MouseButtonEvent(target.x(), target.y(), new MouseButtonInfo(button, InputConstants.MOD_SHIFT));
                final var released = new MouseButtonEvent(target.x(), target.y(), new MouseButtonInfo(button, 0));
                for (int click = 0; click < 2; click++) {
                    assertTrue(screen.mouseClicked(pressed, false));
                    assertTrue(screen.mouseReleased(released));
                }
                network.verify(() -> BedrockNativePlayerInventory.action(owner, menu, 36, NativePlayerInventoryAction.Kind.AUTO_DESTROY), times(2));
                assertEquals(64, menu.getSlot(36).getItem().getCount());
                assertSame(held, menu.getCarried());
                verifyNoInteractions(game.gameMode);
            } finally { screen.discard(); }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void inventoryLayoutsQuickMoveWithAnOccupiedCursorInsteadOfSwappingStacks(final int layout) throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var ordinary = mock(AbstractContainerScreen.class);
        final var options = mock(Options.class);
        final var font = mock(Font.class);
        final var clock = new AtomicLong();
        set(Minecraft.class, game, "gameMode", mock(MultiPlayerGameMode.class));
        when(ordinary.getMenu()).thenReturn(menu);
        when(owner.getConnection()).thenReturn(mock(Connection.class));
        for (final String name : List.of("keyPickItem", "keyDrop", "keyInventory"))
            set(Options.class, options, name, mock(KeyMapping.class));
        set(Minecraft.class, game, "options", options);
        set(Minecraft.class, game, "gui", mock(Gui.class));
        try (final var singleton = mockStatic(Minecraft.class);
             final var network = mockStatic(BedrockNativePlayerInventory.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
            final var cell = new PlayerInventoryUi.Cell(0, 10, -1, 0, 0, 1, false, false, "", Map.of());
            final var state = new PlayerInventoryUi.State(false, true, layout, 2, 5, 2, false, "", "All", "Crafting",
                    List.of(1, 0, 0, 0), List.of(cell), "", -1);
            final var source = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                    GsonUtil.getGson().toJson(state), Map.of(0, new StructuredItem(320, 1, new StructuredDataContainer())));
            final var presentation = new NativePlayerPresentation(source, Map.of(0, new ItemStack(Items.IRON_INGOT)), Map.of(), clock::get);
            final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(), presentation,
                    false, 1, clock::get, () -> true);
            set(Screen.class, screen, "minecraft", game);
            set(Screen.class, screen, "font", font);
            try {
                screen.prepare(font, 640, 360);
                clock.set(1_000_000_000);
                screen.prepare(font, 640, 360);
                menu.getSlot(36).set(new ItemStack(Items.IRON_INGOT, 64));
                final var held = new ItemStack(Items.IRON_INGOT, 7);
                menu.setCarried(held);
                final var target = pointer(screen, draw -> draw.box().node().properties().has("inventory_slot")
                        && draw.box().node().properties().get("inventory_slot").getAsInt() == 36);
                final int button = InputConstants.MOUSE_BUTTON_LEFT;
                final var pressed = new MouseButtonEvent(target.x(), target.y(), new MouseButtonInfo(button, InputConstants.MOD_SHIFT));
                final var released = new MouseButtonEvent(target.x(), target.y(), new MouseButtonInfo(button, 0));
                for (int click = 0; click < 2; click++) {
                    assertTrue(screen.mouseClicked(pressed, false));
                    assertTrue(screen.mouseReleased(released));
                }
                network.verifyNoInteractions();
                assertEquals(64, menu.getSlot(36).getItem().getCount());
                assertSame(held, menu.getCarried());
                verify(game.gameMode, times(2)).handleContainerInput(menu.containerId, 36, 0, ContainerInput.QUICK_MOVE, null);
                verifyNoMoreInteractions(game.gameMode);
            } finally { screen.discard(); }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void hotbarDestroyRequiresItsBackendCapabilityBeforeBecomingPending(final boolean available) throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var connection = mock(Connection.class);
        when(owner.getConnection()).thenReturn(connection);
        when(connection.isConnected()).thenReturn(true);
        when(game.getConnection()).thenReturn(owner);
        game.player = player;
        set(Player.class, player, "inventoryMenu", menu);
        final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
        final var state = new PlayerInventoryUi.State(false, true, 3, 2, 5, 2, false, "", "All", "Crafting",
                List.of(0, 0, 0, 0), List.of(), "", -1);
        final var message = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                GsonUtil.getGson().toJson(state), Map.of());
        final var presentation = new NativePlayerPresentation(message, Map.of(), Map.of(), () -> 0L);
        set(BedrockNativePlayerInventory.class, null, "owner", owner);
        set(BedrockNativePlayerInventory.class, null, "menu", menu);
        set(BedrockNativePlayerInventory.class, null, "presentation", presentation);
        try (final var singleton = mockStatic(Minecraft.class);
             final var screens = mockStatic(BedrockPlayerInventory.class);
             final var network = mockStatic(ClientPlayNetworking.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            screens.when(() -> BedrockPlayerInventory.opening(owner, menu)).thenReturn(1L);
            network.when(() -> ClientPlayNetworking.canSend(NativePlayerInventoryActionPayload.TYPE)).thenReturn(true);
            network.when(() -> ClientPlayNetworking.canSend(NativePlayerInventoryActionPayload.AUTO_DESTROY_TYPE)).thenReturn(available);
            assertEquals(available, BedrockNativePlayerInventory.autoDestroyAvailable(owner, menu));
            assertEquals(available, BedrockNativePlayerInventory.action(owner, menu, 36, NativePlayerInventoryAction.Kind.AUTO_DESTROY));
            assertEquals(!available, presentation.idle());
            network.verify(() -> ClientPlayNetworking.send(argThat(payload -> payload instanceof NativePlayerInventoryActionPayload input
                    && input.type() == NativePlayerInventoryActionPayload.AUTO_DESTROY_TYPE && input.action().target() == 36)), times(available ? 1 : 0));
        } finally {
            set(BedrockNativePlayerInventory.class, null, "presentation", null);
            set(BedrockNativePlayerInventory.class, null, "menu", null);
            set(BedrockNativePlayerInventory.class, null, "owner", null);
        }
    }

    @Test
    void defaultHelpReturnsToTheSameInventoryAndCursorWithoutDispatchingContainerInput() throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var ordinary = mock(AbstractContainerScreen.class);
        final var options = mock(Options.class);
        final var font = mock(Font.class);
        final var clock = new AtomicLong();
        final var logger = mock(Logger.class);
        final var impl = mock(ViaFabricPlusBedrock.class);
        when(impl.logger()).thenReturn(logger);
        game.player = player;
        game.gameMode = mock(MultiPlayerGameMode.class);
        player.containerMenu = menu;
        when(ordinary.getMenu()).thenReturn(menu);
        when(owner.getConnection()).thenReturn(mock(Connection.class));
        for (final String name : List.of("keyPickItem", "keyDrop", "keyInventory"))
            set(Options.class, options, name, mock(KeyMapping.class));
        set(Minecraft.class, game, "options", options);
        set(Minecraft.class, game, "gui", mock(Gui.class));
        try (final var singleton = mockStatic(Minecraft.class); final var entrypoint = mockStatic(ViaFabricPlusBedrock.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            entrypoint.when(ViaFabricPlusBedrock::impl).thenReturn(impl);
            final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
            final var state = new PlayerInventoryUi.State(false, false, 2, 2, 5, 2, true, "", "Recipes", "Crafting",
                    List.of(2, 0, 0, 0), List.of(new PlayerInventoryUi.Cell(0, 1, -1, 0, 2, 0, true, false, "", Map.of()),
                            new PlayerInventoryUi.Cell(1, 1, -1, 0, 2, 0, true, false, "", Map.of())), "", -1);
            final var source = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                    GsonUtil.getGson().toJson(state), Map.of(0, new StructuredItem(320, 1, new StructuredDataContainer()),
                            1, new StructuredItem(321, 1, new StructuredDataContainer())));
            final var bundle = new ItemStack(Items.BUNDLE);
            final var data = new CompoundTag();
            final var storage = new CompoundTag();
            storage.putInt("version", NativeItemStorageData.VERSION);
            storage.putInt("modifier", 4);
            storage.putInt("weight", 0);
            storage.putInt("capacity", 64);
            data.put(NativeItemStorageData.TAG, storage);
            bundle.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            final var presentation = new NativePlayerPresentation(source, Map.of(0, new ItemStack(Items.IRON_INGOT), 1, bundle), Map.of(), clock::get);
            final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(), presentation,
                    false, 1, clock::get, () -> true);
            set(Screen.class, screen, "minecraft", game);
            set(Screen.class, screen, "font", font);
            try {
                screen.prepare(font, 640, 360);
                menu.setCarried(new ItemStack(Items.IRON_INGOT, 3));
                clock.set(1_000_000_000);
                screen.containerTick();
                final var slot = pointer(screen, draw -> draw.box().node().properties().has("inventory_slot")
                        && draw.box().node().properties().get("inventory_slot").getAsInt() == 10
                        && draw.box().node().properties().has("inventory_actions"));
                assertEquals(10, screen.nativeHoveredSlot(slot.x(), slot.y()).index);
                screen.mouseMoved(slot.x(), slot.y());
                final var confirm = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
                assertTrue(screen.keyPressed(confirm));
                assertTrue(screen.keyReleased(confirm));
                verify(game.gameMode).handleContainerInput(0, 10, 0, ContainerInput.PICKUP, player);
                verifyNoMoreInteractions(game.gameMode);
                clearInvocations(game.gameMode);
                final var help = pointer(screen, draw -> draw.box().node().properties().has("button_mappings")
                        && draw.box().node().properties().get("button_mappings").toString().contains("button.help"));
                assertTrue(screen.mouseClicked(help, false));
                screen.containerTick();
                assertTrue(presentation.helping());
                assertTrue(screen.mouseReleased(help));
                clock.addAndGet(1_000_000_000);
                screen.prepare(font, 640, 360);
                final var back = pointer(screen, draw -> draw.box().node().flag("help_close", false));
                screen.mouseMoved(back.x(), back.y());
                assertTrue(screen.keyPressed(confirm));
                assertTrue(screen.keyReleased(confirm));
                screen.containerTick();
                assertFalse(presentation.helping());
                assertEquals(3, menu.getCarried().getCount());
                assertSame(menu, screen.getMenu());
                assertTrue(screen.mouseClicked(help, false));
                screen.containerTick();
                assertTrue(presentation.helping());
                assertTrue(screen.mouseReleased(help));
                screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0));
                assertFalse(presentation.helping());
                verify(player, never()).closeContainer();
                verifyNoInteractions(game.gameMode);
                verifyNoInteractions(logger);
            } finally { screen.discard(); }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3})
    void creativeScrollingAndResizeKeepTheCompleteCatalogAndOriginalFocusedCell(final int layout) throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = new InventoryMenu(inventory, true, player);
        final var owner = mock(ClientPacketListener.class);
        final var ordinary = mock(AbstractContainerScreen.class);
        final var options = mock(Options.class);
        final var font = mock(Font.class);
        final var clock = new AtomicLong();
        final var logger = mock(Logger.class);
        final var impl = mock(ViaFabricPlusBedrock.class);
        when(impl.logger()).thenReturn(logger);
        game.player = player;
        game.gameMode = mock(MultiPlayerGameMode.class);
        player.containerMenu = menu;
        when(ordinary.getMenu()).thenReturn(menu);
        when(owner.getConnection()).thenReturn(mock(Connection.class));
        for (final String name : List.of("keyPickItem", "keyDrop", "keyInventory"))
            set(Options.class, options, name, mock(KeyMapping.class));
        set(Minecraft.class, game, "options", options);
        set(Minecraft.class, game, "gui", mock(Gui.class));
        try (final var singleton = mockStatic(Minecraft.class); final var entrypoint = mockStatic(ViaFabricPlusBedrock.class);
             final var network = mockStatic(BedrockNativePlayerInventory.class, CALLS_REAL_METHODS)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            entrypoint.when(ViaFabricPlusBedrock::impl).thenReturn(impl);
            network.when(() -> BedrockNativePlayerInventory.preferences(any(), any(), any())).thenReturn(true);
            final var ui = new PlayerInventoryUi(new ResourcePackStorage(List.of()).getJsonUiProgram());
            final var cells = IntStream.range(0, 2000).mapToObj(id ->
                    new PlayerInventoryUi.Cell(id, id + 10, -1, 0, 0, 1, false, false, "", Map.of())).toList();
            final var state = new PlayerInventoryUi.State(false, true, layout, 2, 5, 2, false, "", "All", "Crafting",
                    List.of(2000, 0, 0, 0), cells, "", -1);
            final Map<Integer, Item> items = IntStream.range(0, 2000).boxed().collect(Collectors.toMap(id -> id,
                    id -> new StructuredItem(320, 1, new StructuredDataContainer())));
            final var previews = IntStream.range(0, 2000).boxed().collect(Collectors.toMap(id -> id, id -> new ItemStack(Items.IRON_INGOT)));
            final var source = new NativePlayerInventoryMessage(0, 1, 8, 1, ui.exportProgram(false).toString(),
                    GsonUtil.getGson().toJson(state), items);
            final var presentation = new NativePlayerPresentation(source, previews, Map.of(), clock::get);
            final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(), presentation,
                    false, 1, clock::get, () -> true);
            set(Screen.class, screen, "minecraft", game);
            set(Screen.class, screen, "font", font);
            try {
                screen.prepare(font, 640, 360);
                clock.set(1_000_000_000);
                screen.prepare(font, 640, 360);
                final var first = pointer(screen, draw -> draw.box().node().properties().has("recipe_actions"));
                screen.mouseMoved(first.x(), first.y());
                final var input = (NativeContainerInput) get(screen, "nativeInput");
                final var initialRoot = (NativeUiLayout.Box) get(screen, "root");
                final var target = NativeUiFocus.targets(initialRoot, node -> node.properties().has("recipe_actions")).getFirst();
                final var focus = NativeContainerInput.class.getDeclaredMethod("focus", NativeUiFocus.Target.class);
                focus.setAccessible(true);
                focus.invoke(input, target);
                final int selected = input.focused().properties().get("recipe_id").getAsInt();
                assertTrue(screen.mouseScrolled(first.x(), first.y(), 0, -180));
                final var geometry = (NativeContainerGeometry) get(screen, "geometry");
                final var distant = pointer(screen, draw -> draw.box().node().properties().has("recipe_actions"));
                assertTrue(geometry.recipe(distant.x(), distant.y()).id() > 1000);
                assertEquals(selected, input.focused().properties().get("recipe_id").getAsInt());
                screen.prepare(font, 480, 270);
                assertEquals(selected, input.focused().properties().get("recipe_id").getAsInt());
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_DOWN, 0, 0)));
                screen.keyReleased(new KeyEvent(InputConstants.KEY_DOWN, 0, 0));
                assertTrue(input.focused().properties().get("recipe_id").getAsInt() > selected);
                final var root = (NativeUiLayout.Box) get(screen, "root");
                assertFalse(presentation.windows(NativeUiCollectionWindow.visible(root, input.focused())));
                assertEquals(2000, presentation.state().cells().size());
                assertEquals(2000, presentation.message().items().size());
                assertTrue(((Map<?, ?>) get(screen, "recipePreviews")).size() < 200);
                assertTrue(mockingDetails(logger).getInvocations().isEmpty(), () -> mockingDetails(logger).getInvocations().stream()
                        .map(invocation -> Arrays.toString(invocation.getArguments())).collect(Collectors.joining("\n")));
                verifyNoInteractions(game.gameMode);
                final var category = pointer(screen, draw -> draw.box().node().string("focus_identifier", "").equals("construction_tab")
                        && draw.box().node().type().equals("toggle"));
                assertTrue(screen.mouseClicked(category, false));
                assertTrue(screen.mouseReleased(category));
                network.verify(() -> BedrockNativePlayerInventory.preferences(owner, menu,
                        new InventoryOptions(1, 2, false, layout, 2)));
                final int nextLayout = layout == 2 ? 3 : 2;
                final String nextFocus = layout == 2 ? "creative_layout_toggle" : "recipe_book_layout_toggle";
                final var layoutButton = pointer(screen, draw -> draw.box().node().string("focus_identifier", "").equals(nextFocus)
                        && draw.box().node().type().equals("toggle"));
                assertTrue(screen.mouseClicked(layoutButton, false));
                assertTrue(screen.mouseReleased(layoutButton));
                network.verify(() -> BedrockNativePlayerInventory.preferences(owner, menu,
                        new InventoryOptions(5, 2, false, nextLayout, 2)));
                if (layout == 3) {
                    final var stack = new ItemStack(Items.IRON_INGOT, 3);
                    menu.getSlot(36).set(stack);
                    screen.slotClicked(menu.getSlot(36), 36, 0, ContainerInput.QUICK_MOVE);
                    assertEquals(3, menu.getSlot(36).getItem().getCount());
                    assertFalse(presentation.idle());
                    assertEquals(1, mockingDetails(logger).getInvocations().size());
                    verifyNoInteractions(game.gameMode);
                }
            } finally { screen.discard(); }
        }
    }

    private static Object get(final Object target, final String name) throws Exception {
        final var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void set(final Class<?> type, final Object target, final String name, final Object value) throws Exception {
        final var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static MouseButtonEvent pointer(final BedrockNativeContainerScreen screen,
                                           final Predicate<NativeUiPresentation.Draw> matches) throws Exception {
        final var field = BedrockNativeContainerScreen.class.getDeclaredField("draws");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        final var draws = (List<NativeUiPresentation.Draw>) field.get(screen);
        final var box = draws.stream().filter(matches).filter(draw -> draw.enabled() && draw.alpha() > 0)
                .map(draw -> draw.box().visibleBounds()).filter(bounds -> bounds.width() > 0 && bounds.height() > 0).findFirst().orElseThrow();
        return new MouseButtonEvent(box.x() + box.width() / 2, box.y() + box.height() / 2,
                new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
    }
}
