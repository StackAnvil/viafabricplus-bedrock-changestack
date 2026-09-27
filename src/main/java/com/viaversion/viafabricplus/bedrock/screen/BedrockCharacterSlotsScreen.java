/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.AccountWardrobe;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.Slot;
import com.viaversion.viafabricplus.screen.base.VFPScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;
import org.jspecify.annotations.NonNull;

/** Shows the saved Character Creator recipes and Marketplace entitlements for the signed-in account. */
public final class BedrockCharacterSlotsScreen extends VFPScreen {

    public static final Component TITLE = Component.translatable("screen.viafabricplus.bedrock_character_slots");

    private AccountWardrobe wardrobe;
    private int selectedSlot;
    private boolean loading;
    private boolean failed;

    public BedrockCharacterSlotsScreen() {
        super(TITLE, true);
    }

    @Override
    protected void init() {
        super.init();
        final int left = this.width / 2 - 150;
        final int top = Math.max(66, (this.height - 220) / 2);
        for (int index = 0; index < 5; index++) {
            final int slot = index;
            this.addRenderableWidget(Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.slot", index + 1),
                _ -> this.selectedSlot = slot).bounds(left + index * 61, top, 56, 20).build());
        }
        this.addFooter(Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.refresh"), _ -> this.refresh()).build());
        if (this.wardrobe == null && !this.loading) {
            this.refresh();
        }
    }

    @Override
    public void extractRenderState(final @NonNull GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.renderScreenTitle(graphics);
        final int left = this.width / 2 - 150;
        final int top = Math.max(66, (this.height - 220) / 2) + 36;
        if (this.loading && this.wardrobe == null) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.loading"), left, top, ACCENT_COLOR);
            return;
        }
        if (this.wardrobe == null) {
            graphics.textWithWordWrap(this.font, Component.translatable(this.failed
                ? "bedrock_character_slots.viafabricplus.failed" : "bedrock_character_slots.viafabricplus.sign_in"),
                left, top, 300, ACCENT_COLOR);
            return;
        }
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.selected", slot.number()),
            left, top, -1);
        graphics.text(this.font, Component.translatable(slot.occupied()
            ? "bedrock_character_slots.viafabricplus.saved" : "bedrock_character_slots.viafabricplus.empty"),
            left, top + 22, -1);
        if (slot.occupied()) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.pieces", slot.pieceIds().size()),
                left, top + 42, -1);
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.arms", slot.arm()),
                left, top + 62, -1);
        }
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.entitlements",
            this.wardrobe.entitlements().size()), left, top + 94, -1);
        graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.recipe_notice"),
            left, top + 116, 300, ACCENT_COLOR);
    }

    private void refresh() {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.loading) {
            return;
        }
        this.loading = true;
        this.failed = false;
        BedrockCharacterProfiles.load(account).whenComplete((loaded, error) -> this.minecraft.execute(() -> {
            if (this.minecraft.gui.screen() != this) {
                return;
            }
            this.loading = false;
            if (error != null) {
                this.failed = true;
                ViaFabricPlusBedrock.impl().logger().warn("Could not load Bedrock character slots", error);
            } else {
                this.wardrobe = loaded;
            }
        }));
    }

}
