/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.impl.settings;

import com.viaversion.viafabricplus.bedrock.settings.base.FractionSetting;
import com.viaversion.viafabricplus.screen.base.VFPScreen;
import com.viaversion.viafabricplus.screen.base.list.VFPListEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

public final class FractionSettingEntry extends VFPListEntry {
    private final FractionSetting setting;

    public FractionSettingEntry(final FractionSetting setting) { this.setting = setting; }

    @Override
    public @NonNull Component getNarration() {
        return Component.translatable("options.generic_value", this.setting.name(), this.setting.percentage());
    }

    @Override
    public void mappedMouseClicked() {
        new FractionSettingScreen(this.setting).open(Minecraft.getInstance().gui.screen());
    }

    @Override
    public void mappedRender(final GuiGraphicsExtractor graphics, final int entryWidth, final int entryHeight) {
        final var font = Minecraft.getInstance().font;
        final var value = this.setting.percentage();
        final int offset = font.width(value) + 2;
        this.renderScrollableText(graphics, this.setting.name().copy().withStyle(ChatFormatting.GRAY), offset);
        graphics.text(font, value, entryWidth - offset, (entryHeight - font.lineHeight) / 2, VFPScreen.ACCENT_COLOR);
    }
}
