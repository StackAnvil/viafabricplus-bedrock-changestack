/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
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

package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAppearanceStore;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAppearanceStore.SavedSkin;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import com.viaversion.viafabricplus.screen.base.VFPScreen;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.NonNull;

/** Browses custom skins imported earlier on this account. */
public final class BedrockSavedSkinsScreen extends VFPScreen {

    private final BedrockDressingRoomScreen dressingRoom;
    private final BedrockAppearanceStore store = ViaFabricPlusBedrock.impl().appearances();
    private final String accountId = BedrockAppearanceStore.accountId(ViaFabricPlusBedrock.impl().account().get());
    private List<SavedSkin> skins = List.of();
    private int selected;
    private Button previous;
    private Button next;
    private Button use;
    private Button remove;
    private PlayerSkin previewSkin;
    private BedrockPlayerSkins.Preview preview;
    private Component error;

    public BedrockSavedSkinsScreen(final BedrockDressingRoomScreen dressingRoom) {
        super(Component.translatable("bedrock_saved_skins.viafabricplus.title"), true);
        this.dressingRoom = dressingRoom;
    }

    @Override
    protected void init() {
        super.init();
        final int left = this.width / 2 - 150;
        final int top = Math.max(CONTENT_TOP, (this.height - 250) / 2);
        this.previous = this.addRenderableWidget(Button.builder(Component.translatable("bedrock_dressing_room.viafabricplus.previous_skin"),
            _ -> this.changeSkin(-1)).bounds(left, top, 146, 20).build());
        this.next = this.addRenderableWidget(Button.builder(Component.translatable("bedrock_dressing_room.viafabricplus.next_skin"),
            _ -> this.changeSkin(1)).bounds(left + 154, top, 146, 20).build());
        this.use = Button.builder(Component.translatable("bedrock_dressing_room.viafabricplus.use_pack_skin"), _ -> this.wear()).build();
        this.remove = Button.builder(Component.translatable("bedrock_saved_skins.viafabricplus.remove"), _ -> this.removeSelected()).build();
        this.addFooter(this.use, this.remove);
        final PlayerSkinWidget preview = new PlayerSkinWidget(145, Math.min(200, Math.max(60, this.height - top - 90)),
            this.minecraft.getEntityModels(), () -> this.previewSkin);
        preview.setX(left);
        preview.setY(top + 30);
        this.addRenderableWidget(preview);
        this.reload();
    }

    @Override
    public void renderTitle(final GuiGraphicsExtractor graphics) {
        super.renderTitle(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, 32, -1);
    }

    @Override
    public void extractRenderState(final @NonNull GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        final int left = this.width / 2 - 150;
        final int top = Math.max(CONTENT_TOP, (this.height - 250) / 2) + 30;
        if (this.skins.isEmpty()) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_saved_skins.viafabricplus.empty"), left + 157, top + 4, 143, -1);
        } else {
            graphics.textWithWordWrap(this.font, Component.literal(this.skins.get(this.selected).name()), left + 157, top + 4, 143, -1);
            graphics.text(this.font, Component.translatable("bedrock_dressing_room.viafabricplus.pack_skin_number",
                this.selected + 1, this.skins.size()), left + 157, top + 38, ACCENT_COLOR);
        }
        if (this.error != null) {
            graphics.textWithWordWrap(this.font, this.error, left, top + 110, 300, ACCENT_COLOR);
        }
    }

    @Override
    public void removed() {
        this.releasePreview();
        super.removed();
    }

    private void reload() {
        try {
            this.skins = this.store.savedSkins(this.accountId);
        } catch (IOException e) {
            this.skins = List.of();
            this.error = Component.literal(e.getMessage());
        }
        this.selected = this.skins.isEmpty() ? 0 : Math.min(this.selected, this.skins.size() - 1);
        this.showSkin();
    }

    private void changeSkin(final int offset) {
        if (this.skins.isEmpty()) return;
        this.selected = Math.floorMod(this.selected + offset, this.skins.size());
        this.showSkin();
    }

    private void showSkin() {
        this.releasePreview();
        this.previewSkin = null;
        if (!this.skins.isEmpty()) {
            try {
                this.preview = BedrockPlayerSkins.preview(this.store.savedAppearance(this.accountId, this.skins.get(this.selected).id()).skinData(""));
                this.previewSkin = this.preview.skin();
                this.error = null;
            } catch (IOException e) {
                this.error = Component.literal(e.getMessage());
            }
        }
        this.previous.active = this.skins.size() > 1;
        this.next.active = this.skins.size() > 1;
        this.use.active = this.previewSkin != null && this.currentAccount();
        this.remove.active = !this.skins.isEmpty() && this.currentAccount();
    }

    private void wear() {
        if (this.skins.isEmpty() || !this.currentAccount()) return;
        final String id = this.skins.get(this.selected).id();
        this.minecraft.gui.setScreen(this.dressingRoom);
        this.dressingRoom.wearSavedSkin(id);
    }

    private void removeSelected() {
        if (this.skins.isEmpty() || !this.currentAccount()) return;
        try {
            this.store.removeSavedSkin(this.accountId, this.skins.get(this.selected).id());
        } catch (IOException e) {
            this.error = Component.literal(e.getMessage());
        }
        this.reload();
    }

    private boolean currentAccount() {
        return this.accountId.equals(BedrockAppearanceStore.accountId(ViaFabricPlusBedrock.impl().account().get()));
    }

    private void releasePreview() {
        if (this.preview != null) {
            this.preview.close();
            this.preview = null;
        }
    }

}
