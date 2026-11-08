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
import com.viaversion.viaversion.libs.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.viaversion.viafabricplus.api.settings.base.BooleanSetting;
import com.viaversion.viafabricplus.api.settings.base.EnumSetting;
import com.viaversion.viafabricplus.bedrock.settings.impl.BedrockSettings;
import com.viaversion.viafabricplus.bedrock.settings.base.NativeUiScale;
import net.raphimc.viabedrock.api.model.NativeContainerMessage;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPresentation;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiRenderer;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockGuiItemStyle;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.InputType;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponentMap;
import net.raphimc.viabedrock.api.model.NativeBundleTooltipData;
import net.raphimc.viabedrock.api.model.NativeItemStorageData;
import net.raphimc.viabedrock.api.resourcepack.ui.ContainerUi;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;

final class BedrockNativeContainerScreenTest {
    private enum ExitOwner { CURRENT, REPLACED_SCREEN, RETIRED_MENU }

    private enum ReplacementFailure { DECODE, PREPARE, INSTALLED }

    @Test
    void invalidReplacementRestoresOrdinaryStorageWithoutChangingMenuOrCursor() throws Exception {
        replacementFailure(ReplacementFailure.DECODE);
    }

    @Test
    void unsupportedReplacementRestoresOrdinaryStorageWithoutChangingMenuOrCursor() throws Exception {
        replacementFailure(ReplacementFailure.PREPARE);
    }

    @Test
    void replacementFailureRestoresTheOriginalOrdinaryScreenInsteadOfAnOlderNativeScreen() throws Exception {
        replacementFailure(ReplacementFailure.INSTALLED);
    }

    @SuppressWarnings("unchecked")
    private static void replacementFailure(final ReplacementFailure failure) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.IRON_INGOT.builtInRegistryHolder().areComponentsBound())
            Items.IRON_INGOT.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = ChestMenu.threeRows(7, inventory);
        final var carried = new ItemStack(Items.IRON_INGOT, 3);
        menu.setCarried(carried);
        menu.getSlot(0).set(new ItemStack(Items.IRON_INGOT, 1));
        player.containerMenu = menu;
        when(player.getInventory()).thenReturn(inventory);
        final var displayed = new AtomicReference<Screen>();
        final var owner = mock(ClientPacketListener.class);
        final var connection = mock(Connection.class);
        when(owner.getConnection()).thenReturn(connection);
        when(connection.isConnected()).thenReturn(true);
        final var game = mock(Minecraft.class);
        game.player = player;
        game.gameMode = mock(MultiPlayerGameMode.class);
        when(game.getConnection()).thenReturn(owner);
        final var gui = mock(Gui.class);
        when(gui.screen()).thenAnswer(_ -> displayed.get());
        final var guiField = Minecraft.class.getField("gui");
        guiField.setAccessible(true);
        guiField.set(game, gui);
        final var fontField = Minecraft.class.getField("font");
        fontField.setAccessible(true);
        fontField.set(game, mock(Font.class));
        final var window = mock(Window.class);
        when(game.getWindow()).thenReturn(window);
        when(window.getWidth()).thenReturn(640);
        when(window.getHeight()).thenReturn(320);
        when(window.getGuiScale()).thenReturn(1);
        when(window.getGuiScaledWidth()).thenReturn(640);
        when(window.getGuiScaledHeight()).thenReturn(320);
        doAnswer(call -> { ((Runnable) call.getArgument(0)).run(); return null; })
            .when(game).execute(any(Runnable.class));
        doAnswer(call -> { displayed.set(call.getArgument(0)); return null; })
            .when(game).setScreenAndShow(any());
        final var implementation = mock(ViaFabricPlusBedrock.class);
        final var settings = mock(BedrockSettings.class);
        final var enabled = mock(BooleanSetting.class);
        final EnumSetting<NativeUiScale> scale = mock(EnumSetting.class);
        when(implementation.settings()).thenReturn(settings);
        when(implementation.logger()).thenReturn(mock(Logger.class));
        when(settings.nativeInventoryScreens()).thenReturn(enabled);
        when(enabled.isActive()).thenReturn(true);
        when(settings.nativeUiScale()).thenReturn(scale);
        when(scale.value()).thenReturn(NativeUiScale.DEFAULT);
        final var field = BedrockNativeContainers.class.getDeclaredField("PRESENTATIONS");
        field.setAccessible(true);
        final var controller = (NativeContainerPresentationController<ClientPacketListener, AbstractContainerMenu, ?>) field.get(null);
        try (final var singleton = mockStatic(Minecraft.class);
             final var entrypoint = mockStatic(ViaFabricPlusBedrock.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            entrypoint.when(ViaFabricPlusBedrock::impl).thenReturn(implementation);
            final var ordinary = new ContainerScreen(menu, inventory, Component.empty());
            displayed.set(ordinary);
            controller.begin(owner);
            final var title = new ContainerUi.Title("", false);
            final String valid = program().exportProgram(ContainerUi.Kind.CHEST_3_ROWS, title).toString();
            BedrockNativeContainers.accept(owner, new NativeContainerMessage(7, 1, ContainerUi.Kind.CHEST_3_ROWS, "", valid, List.of()), 1);
            final var first = assertInstanceOf(BedrockNativeContainerScreen.class, displayed.get());
            final String replacement = switch (failure) {
                case DECODE -> "{";
                case PREPARE -> program(false).exportProgram(ContainerUi.Kind.CHEST_3_ROWS, title).toString();
                case INSTALLED -> valid;
            };
            BedrockNativeContainers.accept(owner, new NativeContainerMessage(7, 2, ContainerUi.Kind.CHEST_3_ROWS, "", replacement, List.of()), 1);
            if (failure == ReplacementFailure.INSTALLED) {
                final var second = assertInstanceOf(BedrockNativeContainerScreen.class, displayed.get());
                assertNotSame(first, second);
                second.fallback(new IllegalArgumentException("Unsupported replacement image"));
                second.discard();
            }
            assertSame(ordinary, displayed.get());
            assertSame(menu, player.containerMenu);
            assertSame(carried, menu.getCarried());
            assertEquals(3, menu.getCarried().getCount());
            assertEquals(1, menu.getSlot(0).getItem().getCount());
            verify(player, never()).closeContainer();
            verifyNoInteractions(game.gameMode);
            first.discard();
        } finally {
            controller.clear();
        }
    }

    @Test
    void bundleDrawingExtractsThePhysicalItemAndCountWithoutUsingJavaMenuOrQuickcraftState() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.IRON_INGOT.builtInRegistryHolder().areComponentsBound()) Items.IRON_INGOT.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = ChestMenu.threeRows(7, inventory);
        menu.getSlot(1).set(new ItemStack(Items.IRON_INGOT, 1));
        final var ordinary = mock(AbstractContainerScreen.class);
        when(ordinary.getMenu()).thenReturn(menu);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(mock(Minecraft.class));
            final var screen = new BedrockNativeContainerScreen(mock(ClientPacketListener.class), ordinary, inventory,
                Component.empty(), mock(NativeContainerPresentation.class), false, 1, () -> 0, () -> true);
            final var source = new NativeInventoryItemPresentation.BundleTooltip(
                new NativeBundleTooltipData(7, 12, List.of(0, 255, 0, 2), "Bundle", "Empty"), new NativeItemStorageData(4, 8, 64),
                List.of("", "First", "", "Last"), List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT, 255), ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT, 2)));
            final var retained = BedrockNativeContainerScreen.class.getDeclaredField("renderedBundle");
            retained.setAccessible(true);
            retained.set(screen, source);
            final var renderer = mock(NativeUiRenderer.class);
            when(renderer.styled(any(), any(Component.class))).thenAnswer(call -> call.getArgument(1));
            final var rendererField = BedrockNativeContainerScreen.class.getDeclaredField("renderer");
            rendererField.setAccessible(true);
            rendererField.set(screen, renderer);
            final var graphics = mock(GuiGraphicsExtractor.class, withSettings().extraInterfaces(IBedrockGuiItemStyle.class));
            final var pose = new Matrix3x2fStack(8);
            when(graphics.pose()).thenReturn(pose);
            final var style = (IBedrockGuiItemStyle) graphics;
            final var styles = new AtomicReference<>(NativeInventoryItemStyle.NORMAL);
            when(style.stackanvil$itemStyle()).thenAnswer(_ -> styles.get());
            doAnswer(call -> { styles.set(call.getArgument(0)); return null; }).when(style).stackanvil$itemStyle(any(NativeInventoryItemStyle.class));
            final var properties = new JsonObject();
            properties.addProperty("bundle_identity", 7);
            properties.addProperty("bundle_slot", 1);
            properties.addProperty("inventory_count", "bundle");
            properties.addProperty("disabled_filter_visible", true);
            final var node = new NativeUiScene.Node("physical", "custom", properties, List.of(), Integer.MIN_VALUE);
            final var bounds = new NativeUiLayout.Rect(6, 9, 32, 8);
            final var box = new NativeUiLayout.Box(node, bounds, bounds, new NativeUiLayout.Size(32, 8), bounds, 0, List.of());
            doAnswer(call -> {
                final ItemStack extracted = call.getArgument(0);
                assertSame(Items.IRON_INGOT, extracted.getItem());
                assertEquals(255, extracted.getCount());
                assertEquals(new NativeInventoryItemStyle(.5F, .25F), styles.get());
                assertEquals(6, pose.m20());
                assertEquals(9, pose.m21());
                assertEquals(2, pose.m00());
                assertEquals(.5F, pose.m11());
                extracted.setCount(1);
                return null;
            }).when(graphics).item(any(ItemStack.class), eq(0), eq(0));
            final var item = BedrockNativeContainerScreen.class.getDeclaredMethod("item", GuiGraphicsExtractor.class, NativeUiLayout.Box.class, int.class, int.class, float.class);
            item.setAccessible(true);
            item.invoke(screen, graphics, box, 0, 0, .5F);
            verify(graphics).item(any(ItemStack.class), eq(0), eq(0));
            assertEquals(new Matrix3x2f(), pose);
            assertEquals(NativeInventoryItemStyle.NORMAL, styles.get());
            final var count = BedrockNativeContainerScreen.class.getDeclaredMethod("count", GuiGraphicsExtractor.class, NativeUiLayout.Box.class, float.class);
            count.setAccessible(true);
            count.invoke(screen, graphics, box, .5F);
            verify(renderer).label(eq(graphics), eq(box), eq(.5F), argThat(text -> text.getString().equals("99+")));
            assertEquals(255, source.item(1).getCount());
            assertEquals(1, menu.getSlot(1).getItem().getCount());
        }
    }

    @Test
    void authoredPopExitBlocksInputAndClosesOnlyTheStillOwnedScreenOnce() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (final var state : ExitOwner.values()) {
            final var player = mock(LocalPlayer.class);
            final var inventory = new Inventory(player, new EntityEquipment());
            final var menu = ChestMenu.threeRows(7, inventory);
            player.containerMenu = menu;
            final var game = mock(Minecraft.class);
            game.player = player;
            game.gameMode = mock(MultiPlayerGameMode.class);
            final var gui = mock(Gui.class);
            final var guiField = Minecraft.class.getField("gui");
            guiField.setAccessible(true);
            guiField.set(game, gui);
            final var clock = new AtomicLong();
            final var current = new AtomicBoolean(true);
            try (final var singleton = mockStatic(Minecraft.class)) {
                singleton.when(Minecraft::getInstance).thenReturn(game);
                final var screen = new BedrockNativeContainerScreen(mock(ClientPacketListener.class),
                    new ContainerScreen(menu, inventory, Component.empty()), inventory, Component.empty(),
                    new NativeContainerPresentation(program(null, true), ContainerUi.Kind.CHEST_3_ROWS, List.of()),
                    false, 1, clock::get, current::get);
                final var minecraft = Screen.class.getDeclaredField("minecraft");
                minecraft.setAccessible(true);
                minecraft.set(screen, game);
                when(gui.screen()).thenReturn(screen);
                screen.prepare(mock(Font.class), 640, 320);
                clock.set(2_000_000_000L);
                screen.onClose();
                assertTrue(screen.closing());
                verify(player, never()).closeContainer();
                final var mouse = new MouseButtonEvent(110, 60, new MouseButtonInfo(0, 0));
                assertTrue(screen.mouseClicked(mouse, false));
                assertTrue(screen.mouseDragged(mouse, 5, 5));
                assertTrue(screen.mouseReleased(mouse));
                assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
                screen.slotClicked(menu.slots.getFirst(), 0, 0, ContainerInput.PICKUP);
                verifyNoInteractions(game.gameMode);
                clock.set(2_200_000_000L);
                screen.onClose();
                screen.containerTick();
                verify(player, never()).closeContainer();
                if (state == ExitOwner.REPLACED_SCREEN) when(gui.screen()).thenReturn(mock(Screen.class));
                if (state == ExitOwner.RETIRED_MENU) current.set(false);
                clock.set(2_401_000_000L);
                screen.containerTick();
                screen.containerTick();
                verify(player, times(state == ExitOwner.CURRENT ? 1 : 0)).closeContainer();
                screen.discard();
            }
        }
    }

    @Test
    void inventoryPointerEventsDoNotDispatchTheirCancelBinding() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var menu = ChestMenu.threeRows(7, inventory);
        player.containerMenu = menu;
        final var game = mock(Minecraft.class);
        game.player = player;
        game.gameMode = mock(MultiPlayerGameMode.class);
        final var gui = Minecraft.class.getField("gui");
        gui.setAccessible(true);
        gui.set(game, mock(net.minecraft.client.gui.Gui.class));
        final var options = Minecraft.class.getDeclaredField("options");
        options.setAccessible(true);
        options.set(game, mock(net.minecraft.client.Options.class));
        final var pick = net.minecraft.client.Options.class.getDeclaredField("keyPickItem");
        pick.setAccessible(true);
        pick.set(game.options, mock(net.minecraft.client.KeyMapping.class));
        final var clock = new java.util.concurrent.atomic.AtomicLong();
        try (var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var ordinary = new ContainerScreen(menu, inventory, Component.empty());
            final var screen = new BedrockNativeContainerScreen(mock(ClientPacketListener.class), ordinary, inventory,
                    Component.empty(), new NativeContainerPresentation(program(), ContainerUi.Kind.CHEST_3_ROWS, List.of()),
                    false, 1, clock::get, () -> true);
            final var minecraft = Screen.class.getDeclaredField("minecraft");
            minecraft.setAccessible(true);
            minecraft.set(screen, game);
            screen.prepare(mock(Font.class), 640, 320);
            clock.set(1_000_000_000);
            screen.containerTick();
            final var drawsField = BedrockNativeContainerScreen.class.getDeclaredField("draws");
            drawsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            final var draws = (List<NativeUiPresentation.Draw>) drawsField.get(screen);
            int clicked = 0;
            for (final var draw : draws) {
                final var node = draw.box().node();
                final var bounds = draw.box().visibleBounds();
                if (!node.properties().has("inventory_actions") || !node.string("inventory_command", "").equals("close")
                        || !draw.enabled() || draw.alpha() <= 0 || bounds.width() <= 0 || bounds.height() <= 0) continue;
                final double x = bounds.x() + bounds.width() / 2;
                final double y = bounds.y() + bounds.height() / 2;
                assertNotNull(screen.nativeHoveredSlot(x, y));
                for (final int button : List.of(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,
                        com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)) {
                    final var event = new net.minecraft.client.input.MouseButtonEvent(x, y,
                            new net.minecraft.client.input.MouseButtonInfo(button, 0));
                    assertTrue(screen.mouseClicked(event, false));
                    screen.mouseReleased(event);
                }
                clicked++;
            }
            assertTrue(clicked >= menu.slots.size());
            verify(player, never()).closeContainer();
            screen.discard();
        }
    }

    @Test
    void bundledStorageScenesPassTheNativeVisibleControlGate() {
        org.junit.jupiter.api.Assumptions.assumeTrue(
                ContainerUi.class.getResource("/assets/viabedrock/builtin_ui.zip") != null);
        final var ui = new net.raphimc.viabedrock.protocol.storage.ResourcePackStorage(List.of()).getContainerUi();
        for (final var kind : ContainerUi.Kind.values()) {
            final var slots = java.util.stream.IntStream.range(0, kind.containerSlots() + 36)
                    .mapToObj(index -> new ContainerUi.Slot(index, java.util.Map.of("#inventory_stack_count", new com.viaversion.viaversion.libs.gson.JsonPrimitive(0))))
                    .toList();
            final var resolved = ui.resolve(new ContainerUi.MenuView(7, kind, "", slots, java.util.Map.of(), kind.initialData()));
            assertNotNull(resolved, kind.name());
            final var scene = NativeUiScene.parse(resolved.toString(), BedrockNativeContainerScreen.RENDERERS);
            NativeUiScene.validateVisibleControls(scene.root(), BedrockNativeContainerScreen.RENDERERS);
        }
    }

    @Test
    void brewingUsesRealSlotsAndIgnoresRetiredCounterSnapshots() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(ContainerUi.class.getResource("/assets/viabedrock/builtin_ui.zip") != null);
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var level = mock(net.minecraft.client.multiplayer.ClientLevel.class);
        when(player.level()).thenReturn(level);
        when(level.recipeAccess()).thenReturn(mock(net.minecraft.world.item.crafting.RecipeAccess.class));
        final var menu = new net.minecraft.world.inventory.BrewingStandMenu(7, inventory);
        assertTrue(BedrockNativeContainers.matches(menu, ContainerUi.Kind.BREWING_STAND));
        final var listener = mock(ClientPacketListener.class);
        final var ui = new net.raphimc.viabedrock.protocol.storage.ResourcePackStorage(List.of()).getContainerUi();
        final var game = mock(Minecraft.class);
        game.player = player;
        player.containerMenu = menu;
        final var scene = BedrockNativeContainerScreen.class.getDeclaredField("scene");
        scene.setAccessible(true);
        try (var singleton = mockStatic(Minecraft.class); var containers = mockStatic(BedrockNativeContainers.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var ordinary = new net.minecraft.client.gui.screens.inventory.BrewingStandScreen(menu, inventory, Component.empty());
            final var screen = new BedrockNativeContainerScreen(listener, ordinary, inventory, Component.empty(), ui,
                    ContainerUi.Kind.BREWING_STAND, false, 3, List.of(400, 19, 20));
            containers.when(() -> BedrockNativeContainers.current(listener, menu)).thenReturn(true);
            screen.prepare(mock(Font.class), 427, 240);
            final var before = scene.get(screen);
            assertSame(menu, screen.getMenu());
            assertEquals(41, menu.slots.size());
            final var update = new net.raphimc.viabedrock.api.model.NativeContainerData(7, 3, ContainerUi.Kind.BREWING_STAND, List.of(200, 65536, Integer.MAX_VALUE));
            assertFalse(screen.updateData(mock(ClientPacketListener.class), update));
            screen.containerTick();
            assertSame(before, scene.get(screen));
            assertFalse(screen.updateData(listener, new net.raphimc.viabedrock.api.model.NativeContainerData(7, 2, ContainerUi.Kind.BREWING_STAND, update.data())));
            screen.containerTick();
            assertSame(before, scene.get(screen));
            assertTrue(screen.updateData(listener, update));
            screen.containerTick();
            assertNotSame(before, scene.get(screen));
            assertSame(menu, screen.getMenu());
            containers.when(() -> BedrockNativeContainers.current(listener, menu)).thenReturn(false);
            final var applied = scene.get(screen);
            assertFalse(screen.updateData(listener, new net.raphimc.viabedrock.api.model.NativeContainerData(7, 3, ContainerUi.Kind.BREWING_STAND, List.of(0, 0, 0))));
            screen.containerTick();
            assertSame(applied, scene.get(screen));
            screen.discard();
        }
    }

    @Test
    void additionalStorageFamiliesRetainMenuIdentityAndActualClickDispatch() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var player = mock(LocalPlayer.class);
        final var inventory = new Inventory(player, new EntityEquipment());
        final var connection = mock(Connection.class);
        when(connection.isConnected()).thenReturn(true);
        final var listener = mock(ClientPacketListener.class);
        when(listener.getConnection()).thenReturn(connection);
        final var game = mock(Minecraft.class);
        game.player = player;
        game.gameMode = mock(MultiPlayerGameMode.class);
        when(game.getConnection()).thenReturn(listener);
        final var sessions = BedrockNativeContainers.class.getDeclaredField("PRESENTATIONS");
        sessions.setAccessible(true);
        @SuppressWarnings("unchecked")
        final var session = (NativeContainerPresentationController<ClientPacketListener, AbstractContainerMenu, ?>) sessions.get(null);
        final var minecraft = Screen.class.getDeclaredField("minecraft");
        minecraft.setAccessible(true);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            for (final var kind : ContainerUi.Kind.values()) {
                if (kind == ContainerUi.Kind.BREWING_STAND) continue;
                final AbstractContainerMenu menu = switch (kind) {
                    case HOPPER -> new HopperMenu(7, inventory);
                    case BREWING_STAND -> new net.minecraft.world.inventory.BrewingStandMenu(7, inventory);
                    case DISPENSER, DROPPER -> new DispenserMenu(7, inventory);
                    case SHULKER_BOX -> new ShulkerBoxMenu(7, inventory);
                    case CHEST_6_ROWS -> ChestMenu.sixRows(7, inventory);
                    default -> ChestMenu.threeRows(7, inventory);
                };
                assertTrue(BedrockNativeContainers.matches(menu, kind));
                assertEquals(kind.containerSlots() + 36, menu.slots.size());
                assertFalse(BedrockNativeContainers.matches(new HopperMenu(7, inventory),
                        kind == ContainerUi.Kind.HOPPER ? ContainerUi.Kind.DROPPER : kind));
                final AbstractContainerScreen<?> ordinary = switch (menu) {
                    case net.minecraft.world.inventory.BrewingStandMenu brewing -> new net.minecraft.client.gui.screens.inventory.BrewingStandScreen(brewing, inventory, Component.empty());
                    case HopperMenu hopper -> new HopperScreen(hopper, inventory, Component.empty());
                    case DispenserMenu dispenser -> new DispenserScreen(dispenser, inventory, Component.empty());
                    case ShulkerBoxMenu shulker -> new ShulkerBoxScreen(shulker, inventory, Component.empty());
                    case ChestMenu chest -> new ContainerScreen(chest, inventory, Component.empty());
                    default -> throw new AssertionError();
                };
                player.containerMenu = menu;
                session.clear();
                session.begin(listener);
                assertTrue(session.claim(listener, menu, 7, 7, 1));
                final var screen = new BedrockNativeContainerScreen(listener, ordinary, inventory,
                        Component.empty(), program(), kind, false, 1, kind.initialData());
                minecraft.set(screen, game);
                screen.prepare(mock(Font.class), 640, 320);
                assertSame(menu.slots.getFirst(), screen.nativeHoveredSlot(101, 51));
                reset(game.gameMode);
                for (final var input : List.of(ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.QUICK_CRAFT)) {
                    screen.slotClicked(menu.slots.getFirst(), 999, 0, input);
                    verify(game.gameMode).handleContainerInput(7, 0, 0, input, player);
                }
                assertSame(menu, screen.getMenu());
                player.containerMenu = ChestMenu.threeRows(7, inventory);
                assertNull(screen.nativeHoveredSlot(101, 51));
                screen.discard();
            }
        } finally { session.clear(); }
    }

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
                (NativeContainerPresentationController<ClientPacketListener, AbstractContainerMenu, ?>)
                        sessionField.get(null);
        session.clear();
        session.begin(listener);
        assertTrue(session.claim(listener, menu, 7, 7, 1));
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var screen =
                    new BedrockNativeContainerScreen(
                            listener,
                            new ContainerScreen(menu, inventory, Component.empty()),
                            inventory,
                            Component.empty(),
                            program(),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            false,
                            1, List.of());
            screen.prepare(mock(Font.class), 640, 320);
            final var clock = new java.util.concurrent.atomic.AtomicLong();
            final var animated = new BedrockNativeContainerScreen(listener, new ContainerScreen(menu, inventory, Component.empty()), inventory, Component.empty(),
                program(null, true), ContainerUi.Kind.CHEST_3_ROWS, false, 1, List.of(), clock::get);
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
                            listener,
                            new ContainerScreen(menu, inventory, Component.empty()),
                            inventory,
                            Component.empty(),
                            program(false),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            false,
                            1, List.of());
            assertThrows(IllegalArgumentException.class, () -> unsupported.prepare(mock(Font.class), 640, 320));
            final var hiddenUnsupported =
                    new BedrockNativeContainerScreen(
                            listener,
                            new ContainerScreen(menu, inventory, Component.empty()),
                            inventory,
                            Component.empty(),
                            program(true),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            false,
                            1, List.of());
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
            final var reconfigured = mock(ClientPacketListener.class);
            when(reconfigured.getConnection()).thenReturn(connection);
            when(game.getConnection()).thenReturn(reconfigured);
            session.begin(reconfigured);
            assertTrue(session.claim(reconfigured, menu, 7, 7, 1));
            assertNull(screen.nativeHoveredSlot(210, 90));
            reset(game.gameMode);
            dispatch.invoke(screen, menu.slots.get(4), 4, 0, ContainerInput.PICKUP);
            verifyNoInteractions(game.gameMode);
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
            final var screen = new ContainerScreen(menu, inventory, Component.empty());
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
        final var listener = mock(ClientPacketListener.class);
        when(listener.getConnection()).thenReturn(connection);
        when(connection.isConnected()).thenReturn(true);
        when(game.getConnection()).thenReturn(listener);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var screen =
                    new BedrockNativeContainerScreen(
                            listener,
                            new ContainerScreen(menu, inventory, Component.empty()),
                            inventory,
                            Component.empty(),
                            program(),
                            ContainerUi.Kind.CHEST_3_ROWS,
                            true,
                            8, List.of());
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
                        .when(() -> BedrockNativeContainers.current(listener, menu))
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
                final var pending =
                        BedrockNativeContainerScreen.class.getDeclaredField("activationPending");
                pending.setAccessible(true);
                final var retired = mock(ClientPacketListener.class);
                when(retired.getConnection()).thenReturn(connection);
                screen.activationResult(retired,
                        new net.raphimc.viabedrock.api.model.NativeContainerStatus(7, 8, true));
                assertTrue(pending.getBoolean(screen));
                BedrockNativeContainers.failedPresentation(screen, error);
                containers.verify(() -> BedrockNativeContainers.replace(any()), times(1));
                assertFalse(pending.getBoolean(screen));
                networking.verify(
                        () ->
                                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
                                        .send(any()),
                        times(2));
                screen.activationResult(
                        listener,
                        new net.raphimc.viabedrock.api.model.NativeContainerStatus(7, 8, true));
                final var active = BedrockNativeContainerScreen.class.getDeclaredField("activated");
                active.setAccessible(true);
                assertFalse(active.getBoolean(screen));
            }
        }
    }

    @Test
    void resizingARetiredPresentationRestoresOnlyItsStillOpenMenuAndCursor() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.IRON_INGOT.builtInRegistryHolder().areComponentsBound()) Items.IRON_INGOT.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        for (final boolean sameMenu : List.of(true, false)) {
            final var player = mock(LocalPlayer.class);
            final var inventory = new Inventory(player, new EntityEquipment());
            final var menu = ChestMenu.threeRows(7, inventory);
            final var carried = new ItemStack(Items.IRON_INGOT, 3);
            menu.setCarried(carried);
            player.containerMenu = menu;
            final var ordinary = mock(AbstractContainerScreen.class);
            when(ordinary.getMenu()).thenReturn(menu);
            final var game = mock(Minecraft.class);
            when(game.getLastInputType()).thenReturn(InputType.MOUSE);
            when(game.getNarrator()).thenReturn(mock(GameNarrator.class));
            game.player = player;
            game.gameMode = mock(MultiPlayerGameMode.class);
            final var gui = mock(Gui.class);
            final var guiField = Minecraft.class.getField("gui");
            guiField.setAccessible(true);
            guiField.set(game, gui);
            final var owner = mock(ClientPacketListener.class);
            final var connection = mock(Connection.class);
            when(owner.getConnection()).thenReturn(connection);
            when(connection.isConnected()).thenReturn(true);
            when(game.getConnection()).thenReturn(owner);
            final var current = new AtomicBoolean(true);
            final var implementation = mock(ViaFabricPlusBedrock.class);
            when(implementation.logger()).thenReturn(mock(Logger.class));
            try (final var singleton = mockStatic(Minecraft.class);
                 final var entrypoint = mockStatic(ViaFabricPlusBedrock.class)) {
                singleton.when(Minecraft::getInstance).thenReturn(game);
                entrypoint.when(ViaFabricPlusBedrock::impl).thenReturn(implementation);
                final var presentation = new NativeContainerPresentation(program(), ContainerUi.Kind.CHEST_3_ROWS, List.of());
                final var screen = new BedrockNativeContainerScreen(owner, ordinary, inventory, Component.empty(),
                        presentation, false, 1, () -> 0, current::get);
                final var minecraft = Screen.class.getDeclaredField("minecraft");
                minecraft.setAccessible(true);
                minecraft.set(screen, game);
                final var font = Screen.class.getDeclaredField("font");
                font.setAccessible(true);
                font.set(screen, mock(Font.class));
                when(gui.screen()).thenReturn(screen);
                try {
                    screen.init(640, 320);
                    current.set(false);
                    if (!sameMenu) player.containerMenu = ChestMenu.threeRows(8, inventory);
                    assertDoesNotThrow(() -> screen.resize(512, 300));
                    if (sameMenu) verify(game).setScreenAndShow(ordinary);
                    else verify(game, never()).setScreenAndShow(any());
                    assertSame(carried, menu.getCarried());
                    assertEquals(3, menu.getCarried().getCount());
                    verify(player, never()).closeContainer();
                } finally {
                    screen.discard();
                }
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
            final var exitDefinition = animationDefinition.deepCopy();
            final var exit = exitDefinition.getAsJsonObject("value");
            exit.addProperty("duration", .4);
            exit.addProperty("play_event", "screen.exit_pop");
            exit.addProperty("end_event", "screen.exit_end");
            definitions.add("chest.exit", exitDefinition);
            animations.add("@chest.exit");
            root.add("anims", animations);
        }
        final var cell =
                com.viaversion.viaversion.libs.gson.JsonParser.parseString(
                                """
                                {"type":"button","size":[18,18],"button_mappings":[
                                  {"from_button_id":"button.menu_cancel","to_button_id":"button.try_menu_exit","mapping_type":"pressed"},
                                  {"from_button_id":"button.menu_select","to_button_id":"button.container_take_all_place_all","mapping_type":"pressed"}
                                ]}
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
        hostValue.addProperty("type", "screen");
        hostValue.add("controls", JsonParser.parseString("""
                [{"content@$screen_content":{}}]
                """).getAsJsonArray());
        host.add("value", hostValue);
        for (final String name : List.of("chest.small_chest_screen", "chest.large_chest_screen",
                "chest.ender_chest_screen", "chest.shulker_box_screen", "chest.barrel_screen",
                "redstone.hopper_screen", "redstone.dispenser_screen", "redstone.dropper_screen"))
            definitions.add(name, host.deepCopy());
        for (final String name : List.of("chest.small_chest_panel", "chest.large_chest_panel",
                "chest.ender_chest_panel", "chest.shulker_box_panel", "chest.barrel_panel", "redstone.panel"))
            definitions.add(name, definition.deepCopy());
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
