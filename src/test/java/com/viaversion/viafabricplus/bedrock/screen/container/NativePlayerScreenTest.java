/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.mojang.blaze3d.platform.InputConstants;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPresentation;
import com.viaversion.viaversion.util.GsonUtil;
import com.viaversion.viaversion.api.minecraft.data.StructuredDataContainer;
import com.viaversion.viaversion.api.minecraft.item.StructuredItem;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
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
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryMessage;
import net.raphimc.viabedrock.api.model.NativeItemStorageData;
import net.raphimc.viabedrock.api.resourcepack.ui.PlayerInventoryUi;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NativePlayerScreenTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        NativePlayerPresentationTest.bootstrap();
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
            final var presentation = new NativePlayerPresentation(source, Map.of(0, new ItemStack(Items.IRON_INGOT), 1, bundle), clock::get);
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
