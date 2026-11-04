/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.api.settings.base.BooleanSetting;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeCookingPreferenceControl.Kind;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonParser;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.raphimc.viabedrock.api.model.NativeCookingAction;
import net.raphimc.viabedrock.api.model.NativeCookingActionResult;
import net.raphimc.viabedrock.api.model.NativeCookingMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.CookingUi;
import net.raphimc.viabedrock.protocol.model.FurnaceOptions;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

class NativeCookingScreenTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        NativeCookingPresentationTest.bootstrap();
    }

    @Test
    void initialInputAdmissionRetiresMappingsOnceAndPreservesHeldInputOnResize() throws Exception {
        try (final var f = new Fixture()) {
            final var field = BedrockNativeContainerScreen.class.getDeclaredField("nativeInput");
            field.setAccessible(true);
            final var input = (NativeContainerInput) field.get(f.screen);
            f.screen.mouseMoved(f.recipeX, f.recipeY);
            final var first = input.button("button.menu_select", true, 1, f.clock.get(), true);
            assertFalse(first.events().isEmpty());
            assertEquals(2, first.events().getFirst().button().previous());

            f.screen.prepare(mock(Font.class), 640, 320);
            f.screen.mouseMoved(f.recipeX, f.recipeY);
            final var repeated = input.button("button.menu_select", true, 1, f.clock.get(), true);
            assertFalse(repeated.events().isEmpty());
            assertEquals(1, repeated.events().getFirst().button().previous());
            assertFalse(repeated.events().getFirst().button().transition());
        }
    }

    @Test
    void authoredScreenHostOwnsItsGlobalNavigationAcrossAModelRefresh() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            final var key = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
            f.navigation(2, 1, 4, 2, false, NavigationHost.SCREEN);
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyPressed(key));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2)), f.preferences);
            f.navigation(3, 1, 2, 2, false, NavigationHost.SCREEN);
            assertTrue(f.screen.keyPressed(key));
            assertEquals(1, f.preferences.size());
            assertTrue(f.screen.keyReleased(key));
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2), new FurnaceOptions(1, 4, true, 2)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void playerHurtPolicyRequiresTheCoreContractBeforeInput() throws Exception {
        for (final boolean available : List.of(false, true)) {
            try (final var f = new Fixture()) {
                f.enablePreferences();
                f.navigation(2, 1, 4, 2, false, NavigationHost.SCREEN);
                final var before = f.presentation.message();
                final var exported = JsonParser.parseString(before.program()).getAsJsonObject();
                if (available) exported.addProperty("native_hurt_policy", 1);
                else exported.remove("native_hurt_policy");
                exported.getAsJsonObject("definitions").getAsJsonObject("furnace.furnace_screen").getAsJsonObject("value")
                    .addProperty("close_on_player_hurt", true);
                final var changed = NativeCookingMessage.create(CookingUi.fromProgram(exported), before.view(), before.sequence(), 3,
                    before.menuRevision(), before.inventoryRevision(), before.cursorRevision(), before.recipeItems());
                assertTrue(f.controller.accept(f.owner, f.menu, 5, changed, _ -> new ItemStack(Items.IRON_INGOT)));
                f.screen.containerTick();
                assertSame(available ? f.screen : f.ordinary, f.displayed.get());
                if (available) assertTrue(f.screen.closeOnPlayerHurt());
                assertTrue(f.preferences.isEmpty());
                assertTrue(f.sent.isEmpty());
                verifyNoInteractions(f.game.gameMode);
            }
        }
    }

    @Test
    void zeroExtentGlobalNavigationRequiresItsPreferenceChannelBeforeInput() throws Exception {
        try (final var f = new Fixture()) {
            f.navigation(2, 1, 4, 2, false, NavigationHost.PANEL);
            assertSame(f.ordinary, f.displayed.get());
            assertTrue(f.preferences.isEmpty());
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void pointerTabNavigationPublishesCurrentOptionsAndWaitsForItsMatchingModel() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.navigation(2, 1, 4, 2, false, NavigationHost.BUTTON);
            f.menu.setCarried(new ItemStack(Items.IRON_INGOT, 3));
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2)), f.preferences);
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            f.navigation(3, -1, 4, 2, false, NavigationHost.BUTTON);
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertEquals(1, f.preferences.size());
            f.navigation(4, -1, 2, 2, false, NavigationHost.BUTTON);
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2), new FurnaceOptions(1, 4, true, 2)), f.preferences);
            assertEquals(3, f.menu.getCarried().getCount());
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void globalSlotCommandsRetainTheOrdinaryMenuBeforeAnyAction() throws Exception {
        try (final var f = new Fixture()) {
            final var before = f.presentation.message();
            final var exported = JsonParser.parseString(before.program()).getAsJsonObject();
            final var slot = exported.getAsJsonObject("definitions").getAsJsonObject("furnace.slot").getAsJsonObject("value");
            slot.getAsJsonArray("button_mappings").get(0).getAsJsonObject().addProperty("scope", "global");
            final var message = NativeCookingMessage.create(CookingUi.fromProgram(exported), before.view(), before.sequence(), 2,
                before.menuRevision(), before.inventoryRevision(), before.cursorRevision(), before.recipeItems());
            assertTrue(f.controller.accept(f.owner, f.menu, 5, message, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertSame(f.ordinary, f.displayed.get());
            assertTrue(f.sent.isEmpty());
            assertTrue(f.preferences.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void focusedViewTabGroupsTransferFocusAndRetainHeldInputAcrossTheMatchingModel() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            final var key = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
            f.navigation(2, 1, 2, 2, false, NavigationHost.FOCUSED_VIEW_TABS);
            assertSame(f.screen, f.displayed.get());
            final var field = BedrockNativeContainerScreen.class.getDeclaredField("nativeInput");
            field.setAccessible(true);
            final var input = (NativeContainerInput) field.get(f.screen);
            assertTrue(f.screen.keyPressed(key));
            assertEquals(3, input.focused().properties().get("toggle_group_forced_index").getAsInt());
            assertEquals(List.of(new FurnaceOptions(1, 3, true, 2)), f.preferences);
            f.navigation(3, 1, 3, 2, false, NavigationHost.FOCUSED_VIEW_TABS);
            assertTrue(f.screen.keyPressed(key));
            assertEquals(1, f.preferences.size());
            assertTrue(f.screen.keyReleased(key));
            assertTrue(f.screen.keyPressed(key));
            assertEquals(1, input.focused().properties().get("toggle_group_forced_index").getAsInt());
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 3, true, 2), new FurnaceOptions(1, 1, true, 2)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void viewTabGroupsPublishAuthoredSelectionAndKeepHeldInputAcrossTheMatchingModel() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            final var key = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
            f.navigation(2, 1, 2, 2, false, NavigationHost.VIEW_TABS);
            assertSame(f.screen, f.displayed.get());
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyPressed(key));
            assertEquals(List.of(new FurnaceOptions(1, 3, true, 2)), f.preferences);
            f.navigation(3, 1, 3, 2, false, NavigationHost.VIEW_TABS);
            assertTrue(f.screen.keyPressed(key));
            assertEquals(1, f.preferences.size());
            assertTrue(f.screen.keyReleased(key));
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 3, true, 2), new FurnaceOptions(1, 1, true, 2)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void globalScopeTabNavigationPreservesKeyboardOwnershipAcrossTheMatchingModel() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            final var key = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
            f.navigation(2, 1, 4, 2, false, NavigationHost.GLOBAL_PANEL);
            assertSame(f.screen, f.displayed.get());
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2)), f.preferences);
            f.navigation(3, 1, 2, 2, false, NavigationHost.GLOBAL_PANEL);
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2), new FurnaceOptions(1, 4, true, 2)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void globalPanelTabNavigationUsesKeyboardPhasesAndNativeLayoutRules() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            final var key = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
            f.navigation(2, 1, 4, 1, false, NavigationHost.PANEL);
            f.screen.mouseMoved(f.recipeX, f.recipeY);
            f.screen.containerTick();
            assertTrue(f.recipeSelected());
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertTrue(f.preferences.isEmpty());
            assertTrue(f.recipeSelected());
            f.navigation(3, 1, 4, 2, false, NavigationHost.PANEL);
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2)), f.preferences);
            f.screen.containerTick();
            assertFalse(f.recipeSelected());
            f.navigation(4, 1, 2, 2, false, NavigationHost.PANEL);
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2), new FurnaceOptions(1, 4, true, 2)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void recipeHoverSelectionClearsOnExitAndSurvivesUnchangedModelRefreshes() throws Exception {
        try (final var f = new Fixture()) {
            final var before = f.presentation.message();
            final var exported = JsonParser.parseString(before.program()).getAsJsonObject();
            final var recipe = exported.getAsJsonObject("definitions").getAsJsonObject("furnace.recipe").getAsJsonObject("value");
            recipe.getAsJsonArray("button_mappings").add(JsonParser.parseString("""
                {"to_button_id":"button.container_slot_hovered","mapping_type":"pressed"}
                """));
            recipe.add("controls", JsonParser.parseString("""
                [{"selected_recipe":{"type":"panel","bindings":[
                  {"binding_name":"#is_recipe_selected_slot","binding_name_override":"#visible"}]}}]
                """));
            final var message = NativeCookingMessage.create(CookingUi.fromProgram(exported), before.view(), before.sequence(), 2,
                before.menuRevision(), before.inventoryRevision(), before.cursorRevision(), before.recipeItems());
            assertTrue(f.controller.accept(f.owner, f.menu, 5, message, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertSame(f.screen, f.displayed.get());
            assertFalse(f.recipeSelected());
            when(f.window.getWidth()).thenReturn(1280);
            when(f.window.getHeight()).thenReturn(640);
            when(f.mouse.getScaledXPos(f.window)).thenReturn(630D);
            when(f.mouse.getScaledYPos(f.window)).thenReturn(300D);
            doAnswer(call -> {
                f.displayed.set(call.getArgument(0));
                when(f.mouse.getScaledXPos(f.window)).thenReturn(f.recipeX * 2);
                when(f.mouse.getScaledYPos(f.window)).thenReturn(f.recipeY * 2);
                BedrockNativeContainers.screenInstalled(call.getArgument(0));
                return null;
            }).when(f.game).setScreenAndShow(f.screen);
            f.displayed.set(f.ordinary);
            BedrockNativeContainers.replace(f.screen);
            f.screen.containerTick();
            assertTrue(f.recipeSelected());
            final var next = NativeCookingMessage.create(CookingUi.fromProgram(exported), before.view(), before.sequence(), 3,
                before.menuRevision(), before.inventoryRevision(), before.cursorRevision(), before.recipeItems());
            assertTrue(f.controller.accept(f.owner, f.menu, 5, next, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertTrue(f.recipeSelected());
            f.screen.mouseMoved(630, 300);
            f.screen.containerTick();
            assertFalse(f.recipeSelected());
            f.displayed.set(f.ordinary);
            BedrockNativeContainers.screenInstalled(f.screen);
            f.displayed.set(f.screen);
            f.screen.containerTick();
            assertFalse(f.recipeSelected());
            f.screen.mouseMoved(f.recipeX, f.recipeY);
            f.screen.containerTick();
            assertTrue(f.recipeSelected());
            assertTrue(f.sent.isEmpty());
            assertTrue(f.preferences.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void unsupportedFocusedSlotActionsRestoreTheOrdinaryMenuBeforeInput() throws Exception {
        try (final var f = new Fixture()) {
            final var before = f.presentation.message();
            final var exported = JsonParser.parseString(before.program()).getAsJsonObject();
            final var slot = exported.getAsJsonObject("definitions").getAsJsonObject("furnace.slot").getAsJsonObject("value");
            final var mapping = slot.getAsJsonArray("button_mappings").get(0).deepCopy().getAsJsonObject();
            mapping.addProperty("from_button_id", "button.menu_ok");
            mapping.addProperty("mapping_type", "focused");
            slot.addProperty("focus_enabled", true);
            slot.getAsJsonArray("button_mappings").add(mapping);
            final var message = NativeCookingMessage.create(CookingUi.fromProgram(exported), before.view(), before.sequence(), 2,
                before.menuRevision(), before.inventoryRevision(), before.cursorRevision(), before.recipeItems());
            assertTrue(f.controller.accept(f.owner, f.menu, 5, message, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertSame(f.ordinary, f.displayed.get());
            assertTrue(f.sent.isEmpty());
            assertTrue(f.preferences.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void nonConsumingPreferenceEventsComposeBeforePublishingTheFinalOptions() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.preferences(2, Kind.TAB, 4, false, 2);
            final var before = f.presentation.message();
            final var exported = JsonParser.parseString(before.program()).getAsJsonObject();
            final var controls = exported.getAsJsonObject("definitions").getAsJsonObject("furnace.furnace_panel")
                .getAsJsonObject("value").getAsJsonArray("controls");
            final var filter = controls.get(controls.size() - 1).getAsJsonObject().getAsJsonObject("preference").deepCopy();
            filter.addProperty("toggle_name", "toggle.enable_filtering");
            filter.addProperty("consume_hover_events", false);
            for (final var value : filter.getAsJsonArray("button_mappings")) value.getAsJsonObject().addProperty("consume_event", false);
            filter.getAsJsonArray("bindings").get(0).getAsJsonObject().addProperty("binding_name", "#filtering_enabled");
            final var wrapper = new JsonObject();
            wrapper.add("filter_preference", filter);
            controls.add(wrapper);
            final var message = NativeCookingMessage.create(CookingUi.fromProgram(exported), before.view(), before.sequence(), 3,
                before.menuRevision(), before.inventoryRevision(), before.cursorRevision(), before.recipeItems());
            assertTrue(f.controller.accept(f.owner, f.menu, 5, message, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertSame(f.screen, f.displayed.get());
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 2)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void arrowKeysRequireAnAuthoredViewMappingBeforeTheyCanFocusAPreference() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.preferences(2, Kind.FILTER, 4, false, 2);
            final var before = f.presentation.message();
            final var exported = JsonParser.parseString(before.program()).getAsJsonObject();
            final var controls = exported.getAsJsonObject("definitions").getAsJsonObject("furnace.furnace_panel")
                .getAsJsonObject("value").getAsJsonArray("controls");
            controls.asList().removeIf(control -> control.getAsJsonObject().has("view_navigation"));
            final var message = NativeCookingMessage.create(CookingUi.fromProgram(exported), before.view(), before.sequence(), 3,
                before.menuRevision(), before.inventoryRevision(), before.cursorRevision(), before.recipeItems());
            assertTrue(f.controller.accept(f.owner, f.menu, 5, message, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertSame(f.screen, f.displayed.get());
            assertFalse(f.screen.keyPressed(new KeyEvent(InputConstants.KEY_RIGHT, 0, 0)));
            assertFalse(f.screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0)));
            assertTrue(f.preferences.isEmpty());
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void focusedKeyboardPreferencesUseNativePressPhasesAcrossTheMatchingSnapshot() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.preferences(2, Kind.FILTER, 4, false, 2);
            assertTrue(f.screen.keyPressed(new KeyEvent(InputConstants.KEY_RIGHT, 0, 0)));
            final var key = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
            assertTrue(f.screen.keyPressed(key));
            assertEquals(List.of(new FurnaceOptions(1, 4, true, 2)), f.preferences);
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(1, f.preferences.size());
            f.preferences(3, Kind.FILTER, 4, true, 2);
            assertTrue(f.screen.keyPressed(key));
            assertTrue(f.screen.keyReleased(key));
            assertEquals(List.of(new FurnaceOptions(1, 4, true, 2), new FurnaceOptions(1, 4, false, 2)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void layoutPointersPreserveTabAndFilterAndWaitForBothDirections() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.preferences(2, Kind.LAYOUT, 2, true, 0);
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 1)), f.preferences);
            f.preferences(3, Kind.LAYOUT, 2, true, 2);
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertEquals(1, f.preferences.size());
            f.preferences(4, Kind.LAYOUT, 2, true, 1);
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 310, 10)));
            assertEquals(1, f.preferences.size());
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 350, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertEquals(
                    List.of(new FurnaceOptions(1, 2, true, 1), new FurnaceOptions(1, 2, true, 2)),
                    f.preferences);
            f.preferences(5, Kind.LAYOUT, 2, true, 2);
            assertSame(f.screen, f.displayed.get());
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void carriedChangesKeepTheScreenAndMouseRecipesResumeOnlyAfterPutBack() throws Exception {
        for (final int count : List.of(1, 64)) {
            try (final var f = new Fixture()) {
                f.menu.slots.get(3).set(new ItemStack(Items.IRON_INGOT, count));
                f.menu.setCarried(new ItemStack(Items.IRON_INGOT, count));
                f.screen.prepare(mock(Font.class), 640, 320);
                f.screen.containerTick();
                assertSame(f.screen, f.displayed.get());
                assertEquals(count, f.menu.slots.get(3).getItem().getCount());
                assertEquals(count, f.menu.getCarried().getCount());
                assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
                assertTrue(f.screen.mouseDragged(pointer(MOUSE_BUTTON_LEFT, 630, 300), 1, 1));
                assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
                assertTrue(f.sent.isEmpty());
                assertTrue(
                        f.controller.accept(
                                f.owner,
                                f.menu,
                                5,
                                message(2, true),
                                _ -> new ItemStack(Items.IRON_INGOT)));
                f.screen.containerTick();
                assertSame(f.screen, f.displayed.get());
                assertEquals(count, f.menu.getCarried().getCount());
                f.menu.setCarried(ItemStack.EMPTY);
                f.screen.containerTick();
                assertSame(f.screen, f.displayed.get());
                assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
                assertTrue(f.screen.mouseReleased(f.recipePointer(MOUSE_BUTTON_LEFT)));
                assertEquals(
                        List.of(0, 2),
                        f.sent.stream().map(NativeCookingAction::eventPhase).toList());
                assertEquals(count, f.menu.slots.get(3).getItem().getCount());
                verifyNoInteractions(f.game.gameMode);
                verify(f.player, never()).closeContainer();
            }
        }
    }

    @Test
    void carriedItemsPermitTabAndFilterChangesButWaitForTheirMatchingModel() throws Exception {
        for (final Kind kind : List.of(Kind.TAB, Kind.FILTER)) {
            for (final int count : List.of(1, 64)) {
                try (final var f = new Fixture()) {
                    f.enablePreferences();
                    f.menu.setCarried(new ItemStack(Items.IRON_INGOT, count));
                    f.preferences(2, kind, 4, false, 2);
                    assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
                    assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
                    final var expected =
                            new FurnaceOptions(
                                    1, kind == Kind.FILTER ? 4 : 2, kind == Kind.FILTER, 2);
                    assertEquals(List.of(expected), f.preferences);
                    f.preferences(3, kind, 4, false, 2);
                    assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
                    assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
                    assertEquals(List.of(expected), f.preferences);
                    f.preferences(4, kind, expected.leftTab(), expected.filtering(), 2);
                    assertSame(f.screen, f.displayed.get());
                    assertEquals(count, f.menu.getCarried().getCount());
                    assertTrue(f.sent.isEmpty());
                    verifyNoInteractions(f.game.gameMode);
                }
            }
        }
    }

    @Test
    void carriedLayoutSelectionRemainsGuardedUntilPutBack() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.menu.setCarried(new ItemStack(Items.IRON_INGOT, 64));
            f.preferences(2, Kind.LAYOUT, 2, true, 2);
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertTrue(f.preferences.isEmpty());
            assertEquals(64, f.menu.getCarried().getCount());
            f.menu.setCarried(ItemStack.EMPTY);
            f.screen.containerTick();
            assertSame(f.screen, f.displayed.get());
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
            assertEquals(List.of(new FurnaceOptions(1, 2, true, 1)), f.preferences);
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void forcedProfileLayoutControlsRestoreTheOriginalBeforeAcceptingInput() throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.preferences(2, Kind.LAYOUT, 4, false, 2);
            final var before = f.presentation.message();
            final var snapshot = JsonParser.parseString(before.snapshot()).getAsJsonObject();
            snapshot.getAsJsonObject("book").addProperty("forcedRecipeBookLayout", true);
            final var forced =
                    new NativeCookingMessage(
                            before.menuId(),
                            before.sequence(),
                            3,
                            before.menuRevision(),
                            before.inventoryRevision(),
                            before.cursorRevision(),
                            before.program(),
                            snapshot.toString(),
                            before.recipeItems());
            assertTrue(
                    f.controller.accept(
                            f.owner, f.menu, 5, forced, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertSame(f.ordinary, f.displayed.get());
            assertTrue(f.preferences.isEmpty());
            assertTrue(f.sent.isEmpty());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void tabAndFilterPointersWaitForTheMatchingNewSnapshot() throws Exception {
        for (final boolean filter : List.of(false, true)) {
            try (final var f = new Fixture()) {
                f.enablePreferences();
                f.preferences(2, filter ? Kind.FILTER : Kind.TAB, 4, false, 2);
                assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_RIGHT, 310, 10), false));
                assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_RIGHT, 630, 300)));
                assertTrue(f.preferences.isEmpty());
                assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
                assertTrue(f.screen.mouseDragged(pointer(MOUSE_BUTTON_LEFT, 630, 300), 320, 290));
                assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
                final var expected = new FurnaceOptions(1, filter ? 4 : 2, filter, 2);
                assertEquals(List.of(expected), f.preferences);
                f.preferences(3, filter ? Kind.FILTER : Kind.TAB, 4, false, 2);
                assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
                assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
                assertEquals(1, f.preferences.size());
                f.preferences(
                        4,
                        filter ? Kind.FILTER : Kind.TAB,
                        expected.leftTab(),
                        expected.filtering(),
                        2);
                assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
                assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 630, 300)));
                assertEquals(filter ? 2 : 1, f.preferences.size());
                if (filter) assertFalse(f.preferences.getLast().filtering());
                assertTrue(f.sent.isEmpty());
                verifyNoInteractions(f.game.gameMode);
            }
        }
    }

    @Test
    void preferencePointersCannotInterruptRecipeInputAndMissingRepliesRestoreTheOriginal()
            throws Exception {
        try (final var f = new Fixture()) {
            f.enablePreferences();
            f.preferences(2, Kind.FILTER, 4, false, 2);
            assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
            assertTrue(f.screen.mouseReleased(f.recipePointer(MOUSE_BUTTON_LEFT)));
            assertEquals(2, f.sent.size());
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 310, 10)));
            assertTrue(f.preferences.isEmpty());
            for (final var action : List.copyOf(f.sent))
                assertTrue(
                        f.presentation.result(new NativeCookingActionResult(action, true, false)));
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 310, 10)));
            assertEquals(List.of(new FurnaceOptions(1, 4, true, 2)), f.preferences);
            f.clock.set(10_000_000_000L);
            f.screen.containerTick();
            assertSame(f.ordinary, f.displayed.get());
            assertEquals(1, f.preferences.size());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void preferenceCapabilityAndAmbiguousTransportKeepOrdinaryControlsAvailable() throws Exception {
        for (final boolean failTransport : List.of(false, true)) {
            try (final var f = new Fixture()) {
                f.enablePreferences();
                f.preferences(2, Kind.FILTER, 4, false, 2);
                if (failTransport) {
                    f.networking
                            .when(
                                    () ->
                                            ClientPlayNetworking.send(
                                                    any(NativeFurnaceOptionsPayload.class)))
                            .thenThrow(new IllegalStateException("Ambiguous preference transport"));
                    assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_LEFT, 310, 10), false));
                } else {
                    f.networking
                            .when(
                                    () ->
                                            ClientPlayNetworking.canSend(
                                                    NativeFurnaceOptionsPayload.TYPE))
                            .thenReturn(false);
                    f.screen.containerTick();
                }
                assertSame(f.ordinary, f.displayed.get());
                assertTrue(f.preferences.isEmpty());
                assertTrue(f.sent.isEmpty());
                verifyNoInteractions(f.game.gameMode);
            }
        }
    }

    @Test
    void pointerCaptureReleasesTheOriginalCellAfterTheRecipeDisappearsWithoutVanillaDispatch()
            throws Exception {
        try (final var f = new Fixture()) {
            assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
            assertEquals(1, f.sent.size());
            assertEquals(NativeCookingAction.Mode.PRIMARY, f.sent.getFirst().mode());
            assertTrue(f.screen.mouseClicked(pointer(MOUSE_BUTTON_RIGHT, 300, 300), false));
            assertTrue(f.screen.mouseDragged(pointer(MOUSE_BUTTON_LEFT, 300, 300), 279, 279));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_RIGHT, 300, 300)));
            assertEquals(1, f.sent.size());
            final var original = f.presentation.message();
            assertTrue(
                    f.controller.accept(
                            f.owner,
                            f.menu,
                            5,
                            message(2, false),
                            _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 300, 300)));
            assertEquals(2, f.sent.size());
            final var release = f.sent.getLast();
            assertEquals(
                    new NativeCookingAction(
                            5,
                            original.sequence(),
                            original.updateSequence(),
                            original.menuRevision(),
                            original.inventoryRevision(),
                            original.cursorRevision(),
                            7,
                            NativeCookingAction.Mode.PRIMARY,
                            1,
                            2,
                            2),
                    release);
            f.menu.setCarried(new ItemStack(Items.IRON_INGOT));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_LEFT, 900, 900)));
            assertEquals(1, f.menu.getCarried().getCount());
            assertEquals(2, f.sent.size());
            verifyNoInteractions(f.game.gameMode);
            verify(f.player, never()).closeContainer();
        }
    }

    @Test
    void secondaryClicksUseTheirAuthoredCommandAndUnmappedButtonsCannotReachInventoryInput()
            throws Exception {
        try (final var f = new Fixture()) {
            assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_RIGHT), false));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_RIGHT, 400, 400)));
            assertEquals(
                    List.of(NativeCookingAction.Mode.SECONDARY, NativeCookingAction.Mode.SECONDARY),
                    f.sent.stream().map(NativeCookingAction::mode).toList());
            assertEquals(
                    List.of(0, 2), f.sent.stream().map(NativeCookingAction::eventPhase).toList());
            assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_MIDDLE), false));
            assertTrue(f.screen.mouseDragged(pointer(MOUSE_BUTTON_MIDDLE, 400, 400), 1, 1));
            assertTrue(f.screen.mouseReleased(pointer(MOUSE_BUTTON_MIDDLE, 400, 400)));
            assertEquals(2, f.sent.size());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void retiredAuthorityRestoresTheExactOriginalScreenAndReleasesOnce() throws Exception {
        try (final var f = new Fixture()) {
            assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
            f.controller.retire(f.owner, f.menu, 5);
            assertNull(f.controller.current(f.owner, f.menu, 5));
            f.screen.containerTick();
            assertSame(f.ordinary, f.displayed.get());
            assertEquals(
                    List.of(0, 2), f.sent.stream().map(NativeCookingAction::eventPhase).toList());
            f.screen.containerTick();
            assertEquals(2, f.sent.size());
            verify(f.game, times(1)).setScreenAndShow(f.ordinary);
            verify(f.player, never()).closeContainer();
            assertFalse(BedrockNativeContainers.replacing(f.menu));
        }
    }

    @Test
    void retiredScreenCannotRestoreOverAnotherScreenOrReleaseAgainstAReusedMenu() throws Exception {
        try (final var f = new Fixture()) {
            assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
            final var replacement = new FurnaceMenu(5, f.inventory);
            final var other = mock(AbstractContainerScreen.class);
            f.player.containerMenu = replacement;
            f.displayed.set(other);
            f.controller.tick(f.owner, replacement, 5);
            f.screen.containerTick();
            assertSame(other, f.displayed.get());
            assertEquals(1, f.sent.size());
            verify(f.game, never()).setScreenAndShow(any());
        }
    }

    @Test
    void ambiguousPrimarySendFallsBackWithOneNonTransferringTerminalRelease() throws Exception {
        try (final var f = new Fixture()) {
            f.networking
                    .when(() -> ClientPlayNetworking.send(any()))
                    .thenAnswer(
                            call -> {
                                final var action =
                                        ((NativeCookingActionPayload) call.getArgument(0)).action();
                                f.sent.add(action);
                                if (action.eventPhase() == 0) throw new IllegalStateException();
                                return null;
                            });
            assertTrue(f.screen.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
            assertNull(f.controller.current(f.owner, f.menu, 5));
            f.screen.containerTick();
            assertSame(f.ordinary, f.displayed.get());
            assertEquals(
                    List.of(0, 2), f.sent.stream().map(NativeCookingAction::eventPhase).toList());
            assertEquals(2, f.sent.getLast().requestSequence());
            verifyNoInteractions(f.game.gameMode);
        }
    }

    @Test
    void unsupportedVisibleControlsCannotInstallAnInertCookingScreen() throws Exception {
        try (final var f = new Fixture()) {
            final var next = message(2, true);
            final var exported = JsonParser.parseString(next.program()).getAsJsonObject();
            final var panel =
                    exported.getAsJsonObject("definitions")
                            .getAsJsonObject("furnace.furnace_panel")
                            .getAsJsonObject("value");
            final var control = new JsonObject();
            control.add(
                    "unfinished",
                    JsonParser.parseString("{\"type\":\"edit_box\",\"size\":[20,10]}"));
            panel.getAsJsonArray("controls").add(control);
            final var unsupported =
                    new NativeCookingMessage(
                            5,
                            next.sequence(),
                            next.updateSequence(),
                            next.menuRevision(),
                            next.inventoryRevision(),
                            next.cursorRevision(),
                            exported.toString(),
                            next.snapshot(),
                            next.recipeItems());
            assertTrue(
                    f.controller.accept(
                            f.owner, f.menu, 5, unsupported, _ -> new ItemStack(Items.IRON_INGOT)));
            f.screen.containerTick();
            assertSame(f.ordinary, f.displayed.get());
            assertTrue(f.sent.isEmpty());
        }
    }

    @Test
    void productionPresentationRespectsTheScreenSettingAndRestoresOrdinaryControlsWhenCapabilityDisappears()
            throws Exception {
        try (final var f = new Fixture();
                final var viewport =
                        mockStatic(
                                com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiViewport
                                        .class)) {
            viewport.when(com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiViewport::current)
                    .thenReturn(
                            new com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiViewport(
                                    640, 320, 1, 1));
            final var font = Minecraft.class.getField("font");
            font.setAccessible(true);
            font.set(f.game, mock(Font.class));
            f.displayed.set(f.ordinary);
            assertFalse(
                    BedrockNativeCooking.action(
                            f.owner, f.menu, 7, NativeCookingAction.Mode.PRIMARY, 0));
            final var present =
                    BedrockNativeCooking.class.getDeclaredMethod("present", Minecraft.class);
            present.setAccessible(true);
            when(f.nativeInventoryScreens.isActive()).thenReturn(false);
            present.invoke(null, f.game);
            assertSame(f.ordinary, f.displayed.get());
            assertTrue(f.sent.isEmpty());
            verify(f.player, never()).closeContainer();
            when(f.nativeInventoryScreens.isActive()).thenReturn(true);
            present.invoke(null, f.game);
            final var installed =
                    assertInstanceOf(BedrockNativeContainerScreen.class, f.displayed.get());
            try {
                assertTrue(installed.presents(f.presentation));
                assertSame(f.ordinary, installed.original());
                assertSame(f.menu, installed.getMenu());
                present.invoke(null, f.game);
                assertSame(installed, f.displayed.get());
                final var minecraft = Screen.class.getDeclaredField("minecraft");
                minecraft.setAccessible(true);
                minecraft.set(installed, f.game);
                assertTrue(installed.mouseClicked(f.recipePointer(MOUSE_BUTTON_LEFT), false));
                assertEquals(1, f.sent.size());
                f.controller.capability(f.owner, true);
                f.controller.capability(f.owner, false);
                f.networking
                        .when(() -> ClientPlayNetworking.canSend(NativeCookingActionPayload.TYPE))
                        .thenReturn(false);
                installed.containerTick();
                assertSame(f.ordinary, f.displayed.get());
                assertEquals(1, f.sent.size());
                verify(f.player, never()).closeContainer();
                assertFalse(BedrockNativeContainers.replacing(f.menu));
            } finally {
                installed.discard();
            }
        }
    }

    private static MouseButtonEvent pointer(final int button, final double x, final double y) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
    }

    @SuppressWarnings("unchecked")
    private static final class Fixture implements AutoCloseable {
        final MockedStatic<Minecraft> singleton;
        final MockedStatic<ClientPlayNetworking> networking;
        final MockedStatic<ViaFabricPlusBedrock> entrypoint;
        final Minecraft game = mock(Minecraft.class);
        final BooleanSetting nativeInventoryScreens = mock(BooleanSetting.class);
        final MouseHandler mouse = mock(MouseHandler.class);
        final Window window = mock(Window.class);
        final LocalPlayer player = player();
        final Inventory inventory = new Inventory(player, new EntityEquipment());
        final FurnaceMenu menu = new FurnaceMenu(5, this.inventory);
        final ClientPacketListener owner = mock(ClientPacketListener.class);
        final AbstractContainerScreen<FurnaceMenu> ordinary = mock(AbstractContainerScreen.class);
        final AtomicReference<Screen> displayed = new AtomicReference<>();
        final List<NativeCookingAction> sent = new ArrayList<>();
        final List<FurnaceOptions> preferences = new ArrayList<>();
        final AtomicLong clock = new AtomicLong();
        final NativeCookingPresentationController<
                        ClientPacketListener, net.minecraft.world.inventory.AbstractContainerMenu>
                controller;
        final NativeCookingPresentation presentation;
        final BedrockNativeContainerScreen screen;
        final double recipeX, recipeY;

        MouseButtonEvent recipePointer(final int button) {
            return pointer(button, this.recipeX, this.recipeY);
        }

        boolean recipeSelected() throws Exception {
            final var field = BedrockNativeContainerScreen.class.getDeclaredField("draws");
            field.setAccessible(true);
            final var draws = (List<com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPresentation.Draw>) field.get(this.screen);
            return draws.stream().anyMatch(draw -> draw.box().node().name().equals("selected_recipe"));
        }

        private static LocalPlayer player() {
            final var player = mock(LocalPlayer.class);
            final var level = mock(net.minecraft.client.multiplayer.ClientLevel.class);
            when(player.level()).thenReturn(level);
            when(level.recipeAccess())
                    .thenReturn(mock(net.minecraft.world.item.crafting.RecipeAccess.class));
            return player;
        }

        Fixture() throws Exception {
            this.singleton = mockStatic(Minecraft.class);
            this.networking = mockStatic(ClientPlayNetworking.class);
            this.entrypoint = mockStatic(ViaFabricPlusBedrock.class);
            try {
                this.singleton.when(Minecraft::getInstance).thenReturn(this.game);
                final var mouseHandler = Minecraft.class.getField("mouseHandler");
                mouseHandler.setAccessible(true);
                mouseHandler.set(this.game, this.mouse);
                when(this.game.getWindow()).thenReturn(this.window);
                when(this.window.getWidth()).thenReturn(640);
                when(this.window.getHeight()).thenReturn(320);
                when(this.window.getGuiScale()).thenReturn(1);
                this.game.player = this.player;
                this.game.gameMode = mock(MultiPlayerGameMode.class);
                final var options = mock(net.minecraft.client.Options.class);
                final var optionsField = Minecraft.class.getDeclaredField("options");
                optionsField.setAccessible(true);
                optionsField.set(this.game, options);
                final var pick = net.minecraft.client.Options.class.getDeclaredField("keyPickItem");
                pick.setAccessible(true);
                pick.set(options, mock(net.minecraft.client.KeyMapping.class));
                this.player.containerMenu = this.menu;
                final var connection = mock(Connection.class);
                when(connection.isConnected()).thenReturn(true);
                when(this.owner.getConnection()).thenReturn(connection);
                when(this.game.getConnection()).thenReturn(this.owner);
                when(this.player.getInventory()).thenReturn(this.inventory);
                when(this.ordinary.getMenu()).thenReturn(this.menu);
                when(this.ordinary.getTitle()).thenReturn(Component.empty());
                final var gui = mock(Gui.class);
                when(gui.screen()).thenAnswer(_ -> this.displayed.get());
                final var field = Minecraft.class.getField("gui");
                field.setAccessible(true);
                field.set(this.game, gui);
                doAnswer(
                                call -> {
                                    this.displayed.set(call.getArgument(0));
                                    BedrockNativeContainers.screenInstalled(call.getArgument(0));
                                    return null;
                                })
                        .when(this.game)
                        .setScreenAndShow(any());
                final var implementation = mock(ViaFabricPlusBedrock.class);
                final var settings = mock(com.viaversion.viafabricplus.bedrock.settings.impl.BedrockSettings.class);
                @SuppressWarnings("unchecked")
                final com.viaversion.viafabricplus.api.settings.base.EnumSetting<com.viaversion.viafabricplus.bedrock.settings.base.NativeUiScale> uiScale =
                        mock(com.viaversion.viafabricplus.api.settings.base.EnumSetting.class);
                when(implementation.settings()).thenReturn(settings);
                when(settings.nativeInventoryScreens()).thenReturn(this.nativeInventoryScreens);
                when(this.nativeInventoryScreens.isActive()).thenReturn(true);
                when(settings.nativeUiScale()).thenReturn(uiScale);
                when(uiScale.value()).thenReturn(com.viaversion.viafabricplus.bedrock.settings.base.NativeUiScale.DEFAULT);
                when(implementation.logger())
                        .thenReturn(mock(org.apache.logging.log4j.Logger.class));
                this.entrypoint.when(ViaFabricPlusBedrock::impl).thenReturn(implementation);
                final var presentations =
                        BedrockNativeCooking.class.getDeclaredField("PRESENTATIONS");
                presentations.setAccessible(true);
                this.controller =
                        (NativeCookingPresentationController<
                                        ClientPacketListener,
                                        net.minecraft.world.inventory.AbstractContainerMenu>)
                                presentations.get(null);
                this.controller.begin(this.owner);
                assertTrue(
                        this.controller.accept(
                                this.owner,
                                this.menu,
                                5,
                                message(1, true),
                                _ -> new ItemStack(Items.IRON_INGOT)));
                this.presentation = this.controller.current(this.owner, this.menu, 5);
                this.screen =
                        new BedrockNativeContainerScreen(
                                this.owner,
                                this.ordinary,
                                this.inventory,
                                Component.empty(),
                                this.presentation,
                                false,
                                this.presentation.message().sequence(),
                                this.clock::get,
                                () ->
                                        this.controller.current(this.owner, this.menu, 5)
                                                == this.presentation);
                final var minecraft = Screen.class.getDeclaredField("minecraft");
                minecraft.setAccessible(true);
                minecraft.set(this.screen, this.game);
                this.screen.prepare(mock(Font.class), 640, 320);
                final var drawsField = BedrockNativeContainerScreen.class.getDeclaredField("draws");
                drawsField.setAccessible(true);
                final var draws =
                        (List<
                                        com.viaversion.viafabricplus.bedrock.screen.ui
                                                .NativeUiPresentation.Draw>)
                                drawsField.get(this.screen);
                final var cell =
                        draws.stream()
                                .filter(
                                        draw ->
                                                draw.box()
                                                        .node()
                                                        .properties()
                                                        .has("recipe_actions"))
                                .findFirst()
                                .orElseThrow()
                                .box()
                                .visibleBounds();
                this.recipeX = cell.x() + cell.width() / 2;
                this.recipeY = cell.y() + cell.height() / 2;
                this.displayed.set(this.screen);
                this.networking
                        .when(() -> ClientPlayNetworking.canSend(NativeCookingActionPayload.TYPE))
                        .thenReturn(true);
                this.networking
                        .when(() -> ClientPlayNetworking.send(any()))
                        .thenAnswer(
                                call -> {
                                    final var payload = call.getArgument(0);
                                    if (payload instanceof NativeCookingActionPayload action)
                                        this.sent.add(action.action());
                                    else if (payload
                                            instanceof NativeFurnaceOptionsPayload preference)
                                        this.preferences.add(preference.options());
                                    else fail("Unexpected payload");
                                    return null;
                                });
            } catch (final Exception | Error failure) {
                this.entrypoint.close();
                this.networking.close();
                this.singleton.close();
                throw failure;
            }
        }

        void enablePreferences() throws Exception {
            final var field = BedrockFurnacePreferences.class.getDeclaredField("STATE");
            field.setAccessible(true);
            ((NativeFurnacePreferenceState<ClientPacketListener>) field.get(null))
                    .begin(this.owner);
            this.networking
                    .when(() -> ClientPlayNetworking.canSend(NativeFurnaceOptionsPayload.TYPE))
                    .thenReturn(true);
        }

        void preferences(
                final long update,
                final Kind kind,
                final int tab,
                final boolean filtering,
                final int layout) {
            final var next = message(update, true);
            final var exported = JsonParser.parseString(next.program()).getAsJsonObject();
            final var panel =
                    exported.getAsJsonObject("definitions")
                            .getAsJsonObject("furnace.furnace_panel")
                            .getAsJsonObject("value");
            final var mappings = new com.viaversion.viaversion.libs.gson.JsonArray();
            for (final String direction : List.of("up", "down", "left", "right")) {
                final var mapping = new JsonObject();
                mapping.addProperty("from_button_id", "button.menu_" + direction);
                mapping.addProperty("to_button_id", "button.menu_" + direction);
                mapping.addProperty("mapping_type", "global");
                mapping.addProperty("scope", "view");
                mappings.add(mapping);
            }
            final var navigation = new JsonObject();
            navigation.addProperty("type", "input_panel");
            navigation.addProperty("hover_enabled", false);
            navigation.add("button_mappings", mappings);
            final var navigationControl = new JsonObject();
            navigationControl.add("view_navigation", navigation);
            panel.getAsJsonArray("controls").add(navigationControl);
            final var control =
                    JsonParser.parseString(
                                    """
                                    {"preference":{"type":"toggle","size":[20,20],"anchor_from":"top_left","anchor_to":"top_left","offset":[300,0],
                                    "toggle_name":"navigation_tab","toggle_group_forced_index":2,"focus_enabled":true,
                                    "button_mappings":[{"from_button_id":"button.menu_select","to_button_id":"button.menu_select","mapping_type":"pressed"},
                                    {"from_button_id":"button.menu_ok","to_button_id":"button.menu_select","mapping_type":"focused"}],
                                    "bindings":[{"binding_name":"#is_left_tab_items","binding_name_override":"#toggle_state"}]}}
                                    """)
                            .getAsJsonObject();
            if (kind == Kind.FILTER) {
                final var toggle = control.getAsJsonObject("preference");
                toggle.addProperty("toggle_name", "toggle.enable_filtering");
                toggle.getAsJsonArray("bindings")
                        .get(0)
                        .getAsJsonObject()
                        .addProperty("binding_name", "#filtering_enabled");
            }
            if (kind == Kind.LAYOUT) {
                final var toggle = control.getAsJsonObject("preference");
                toggle.addProperty("toggle_name", "layout_toggle");
                toggle.addProperty("toggle_group_forced_index", 1);
                toggle.getAsJsonArray("bindings")
                        .get(0)
                        .getAsJsonObject()
                        .addProperty("binding_name", "#is_survival_layout");
                final var other = control.deepCopy();
                final var opposite = other.getAsJsonObject("preference");
                opposite.addProperty("toggle_group_forced_index", 2);
                opposite.getAsJsonArray("offset")
                        .set(0, new com.viaversion.viaversion.libs.gson.JsonPrimitive(340));
                opposite.getAsJsonArray("bindings")
                        .get(0)
                        .getAsJsonObject()
                        .addProperty("binding_name", "#is_recipe_book_layout");
                final var sibling = new JsonObject();
                sibling.add("other_layout", opposite);
                panel.getAsJsonArray("controls").add(sibling);
            }
            panel.getAsJsonArray("controls").add(control);
            final var book = next.view().book();
            final var changedBook =
                    new CookingUi.Book(
                            layout,
                            book.forcedRecipeBookLayout(),
                            tab,
                            filtering,
                            book.foodCount(),
                            book.itemCount(),
                            book.blockCount(),
                            book.tabLabel(),
                            book.searchText(),
                            book.selection(),
                            book.catalog(),
                            book.visibleRecipes());
            final var view = next.view();
            final var changedView =
                    new CookingUi.MenuView(
                            view.menuId(),
                            view.family(),
                            view.title(),
                            view.slots(),
                            view.cursor(),
                            view.progress(),
                            changedBook);
            final var program = CookingUi.fromProgram(exported);
            final var changed =
                    NativeCookingMessage.create(
                            program,
                            changedView,
                            next.sequence(),
                            update,
                            next.menuRevision(),
                            next.inventoryRevision(),
                            next.cursorRevision(),
                            next.recipeItems());
            assertTrue(
                    this.controller.accept(
                            this.owner,
                            this.menu,
                            5,
                            changed,
                            _ -> new ItemStack(Items.IRON_INGOT)));
            this.screen.containerTick();
            assertSame(this.screen, this.displayed.get());
        }

        @Override
        public void close() {
            try {
                this.screen.discard();
                this.controller.clear(this.owner);
            } finally {
                this.entrypoint.close();
                this.networking.close();
                this.singleton.close();
            }
        }

        void navigation(final long update, final int delta, final int tab, final int layout, final boolean forced, final NavigationHost host) {
            final var source = message(update, true);
            final var exported = JsonParser.parseString(source.program()).getAsJsonObject();
            final var recipe = exported.getAsJsonObject("definitions").getAsJsonObject("furnace.recipe").getAsJsonObject("value");
            recipe.getAsJsonArray("button_mappings").add(JsonParser.parseString("""
                {"to_button_id":"button.container_slot_hovered","mapping_type":"pressed"}
                """));
            recipe.add("controls", JsonParser.parseString("""
                [{"selected_recipe":{"type":"panel","bindings":[
                  {"binding_name":"#is_recipe_selected_slot","binding_name_override":"#visible"}]}}]
                """));
            final var control = JsonParser.parseString(host != NavigationHost.BUTTON ? """
                {"type":"input_panel","size":[0,0],"button_mappings":[
                 {"from_button_id":"button.menu_ok","mapping_type":"global"}]}
                """ : """
                {"type":"button","size":[20,20],"offset":[300,0],"anchor_from":"top_left","anchor_to":"top_left",
                 "focus_enabled":true,"button_mappings":[
                  {"from_button_id":"button.menu_select","mapping_type":"pressed"},
                  {"from_button_id":"button.menu_ok","mapping_type":"focused"}]}
                """).getAsJsonObject();
            for (final var value : control.getAsJsonArray("button_mappings"))
                value.getAsJsonObject().addProperty("to_button_id", delta < 0 ? "button.left_panel_tab_decrement" : "button.left_panel_tab_increment");
            if (host == NavigationHost.VIEW_TABS || host == NavigationHost.FOCUSED_VIEW_TABS) {
                for (final var value : control.getAsJsonArray("button_mappings")) {
                    value.getAsJsonObject().addProperty("to_button_id", delta < 0 ? "button.menu_tab_left" : "button.menu_tab_right");
                    value.getAsJsonObject().addProperty("scope", "view");
                }
                final var controls = exported.getAsJsonObject("definitions").getAsJsonObject("furnace.furnace_panel")
                    .getAsJsonObject("value").getAsJsonArray("controls");
                for (final int index : List.of(3, 1, 2)) {
                    final var toggle = new JsonObject();
                    toggle.addProperty("type", "toggle");
                    toggle.addProperty("focus_enabled", host == NavigationHost.FOCUSED_VIEW_TABS);
                    toggle.addProperty("toggle_name", "navigation_tab");
                    toggle.addProperty("toggle_group_forced_index", index);
                    toggle.add("size", JsonParser.parseString("[20,20]"));
                    final var binding = new JsonObject();
                    binding.addProperty("binding_name", "#is_left_tab_" + List.of("food", "items", "blocks").get(index - 1));
                    binding.addProperty("binding_name_override", "#toggle_state");
                    final var bindings = new com.viaversion.viaversion.libs.gson.JsonArray();
                    bindings.add(binding);
                    toggle.add("bindings", bindings);
                    final var wrapped = new JsonObject();
                    wrapped.add("tab" + index, toggle);
                    controls.add(wrapped);
                }
            }
            if (host == NavigationHost.GLOBAL_PANEL) {
                for (final var value : control.getAsJsonArray("button_mappings")) value.getAsJsonObject().addProperty("scope", "global");
            }
            if (host == NavigationHost.SCREEN) {
                exported.getAsJsonObject("definitions").getAsJsonObject("furnace.furnace_screen").getAsJsonObject("value")
                    .add("button_mappings", control.getAsJsonArray("button_mappings"));
            } else {
                final var wrapped = new JsonObject();
                wrapped.add("navigation", control);
                exported.getAsJsonObject("definitions").getAsJsonObject("furnace.furnace_panel").getAsJsonObject("value")
                    .getAsJsonArray("controls").add(wrapped);
            }
            final var view = source.view();
            final var book = view.book();
            final var changedBook = new CookingUi.Book(layout, forced, tab, true, book.foodCount(), book.itemCount(), book.blockCount(),
                book.tabLabel(), book.searchText(), book.selection(), book.catalog(), book.visibleRecipes());
            final var changedView = new CookingUi.MenuView(view.menuId(), view.family(), view.title(), view.slots(), view.cursor(), view.progress(), changedBook);
            final var changed = NativeCookingMessage.create(CookingUi.fromProgram(exported), changedView, source.sequence(), update,
                source.menuRevision(), source.inventoryRevision(), source.cursorRevision(), source.recipeItems());
            assertTrue(this.controller.accept(this.owner, this.menu, 5, changed, _ -> new ItemStack(Items.IRON_INGOT)));
            this.screen.containerTick();
        }
    }

    private static NativeCookingMessage message(final long update, final boolean recipeVisible) {
        final var source = NativeCookingPresentationTest.message(CookingUi.Family.FURNACE, update);
        final var previous = source.view();
        final var book = previous.book();
        final var selected =
                new CookingUi.Book(
                        book.layout(),
                        book.forcedRecipeBookLayout(),
                        book.tab(),
                        book.filtering(),
                        book.foodCount(),
                        book.itemCount(),
                        book.blockCount(),
                        book.tabLabel(),
                        book.searchText(),
                        book.selection(),
                        book.catalog(),
                        recipeVisible ? Set.of(7) : Set.of());
        final var view =
                new CookingUi.MenuView(
                        5,
                        previous.family(),
                        previous.title(),
                        previous.slots(),
                        previous.cursor(),
                        previous.progress(),
                        selected);
        return NativeCookingMessage.create(
                program(),
                view,
                source.sequence(),
                update,
                source.menuRevision(),
                source.inventoryRevision(),
                source.cursorRevision(),
                source.recipeItems());
    }

    private enum NavigationHost { BUTTON, PANEL, SCREEN, GLOBAL_PANEL, VIEW_TABS, FOCUSED_VIEW_TABS }

    private static CookingUi program() {
        final var definitions = new JsonObject();
        final var root =
                JsonParser.parseString("{\"type\":\"panel\",\"size\":[640,320],\"controls\":[]}")
                        .getAsJsonObject();
        definitions.add(
                "furnace.slot",
                definition(
                        JsonParser.parseString(
                                        """
                                        {"type":"button","size":[18,18],"button_mappings":[
                                         {"from_button_id":"button.menu_select","to_button_id":"button.container_take_all_place_all","mapping_type":"pressed"}]}
                                        """)
                                .getAsJsonObject()));
        definitions.add(
                "furnace.recipe",
                definition(
                        JsonParser.parseString(
                                        """
                                        {"type":"button","size":[18,18],"button_mappings":[
                                         {"from_button_id":"button.menu_select","to_button_id":"button.recipe_select","mapping_type":"pressed"},
                                         {"from_button_id":"button.menu_secondary_select","to_button_id":"button.recipe_secondary","mapping_type":"pressed"}],
                                         "bindings":[{"binding_type":"collection_details","binding_collection_name":"recipe_book"}]}
                                        """)
                                .getAsJsonObject()));
        int y = 60;
        for (final String collection :
                List.of(
                        "furnace_ingredient_items",
                        "furnace_fuel_items",
                        "furnace_output_items",
                        "inventory_items",
                        "hotbar_items",
                        "recipe_book")) {
            final var grid =
                    JsonParser.parseString(
                                    "{\"type\":\"grid\",\"anchor_from\":\"top_left\",\"anchor_to\":\"top_left\"}")
                            .getAsJsonObject();
            grid.addProperty("collection_name", collection);
            grid.addProperty(
                    "grid_item_template",
                    collection.equals("recipe_book") ? "furnace.recipe" : "furnace.slot");
            grid.add(
                    "grid_dimensions",
                    JsonParser.parseString(
                            collection.equals("inventory_items")
                                    ? "[9,3]"
                                    : collection.equals("hotbar_items") ? "[9,1]" : "[1,1]"));
            grid.add(
                    "size",
                    JsonParser.parseString(
                            collection.equals("inventory_items")
                                    ? "[162,54]"
                                    : collection.equals("hotbar_items") ? "[162,18]" : "[18,18]"));
            grid.add(
                    "offset",
                    JsonParser.parseString(
                            collection.equals("recipe_book")
                                    ? "[20,20]"
                                    : collection.equals("hotbar_items")
                                            ? "[100,210]"
                                            : "[100," + y + "]"));
            final var control = new JsonObject();
            control.add(collection, grid);
            root.getAsJsonArray("controls").add(control);
            y += 30;
        }
        definitions.add("furnace.furnace_panel", definition(root));
        definitions.add(
                "furnace.furnace_screen",
                definition(
                        JsonParser.parseString("""
                            {"type":"screen","size":[640,320],"$screen_content":"furnace.furnace_panel",
                             "controls":[{"root_screen_panel@$screen_content":{}}]}
                            """)
                                .getAsJsonObject()));
        final var exported = new JsonObject();
        exported.add("definitions", definitions);
        exported.addProperty("cooking_family", "FURNACE");
        exported.add(
                "globals",
                JsonParser.parseString("{\"$container_title\":\"\",\"$localize_title\":false}"));
        return CookingUi.fromProgram(exported);
    }

    private static JsonObject definition(final JsonObject value) {
        final var definition = new JsonObject();
        definition.addProperty("parent", "");
        definition.add("value", value);
        return definition;
    }
}
