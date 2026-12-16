/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.impl.settings;

import com.viaversion.viafabricplus.bedrock.settings.base.FractionSetting;
import com.viaversion.viafabricplus.screen.base.VFPScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

public final class FractionSettingScreen extends VFPScreen {
    private final FractionSetting setting;

    public FractionSettingScreen(final FractionSetting setting) {
        super(setting.name(), true);
        this.setting = setting;
    }

    @Override
    protected void init() {
        super.init();
        final int sliderWidth = Math.min(300, this.width - 40);
        this.addRenderableWidget(new FractionSlider((this.width - sliderWidth) / 2, this.height / 2 - 10,
                sliderWidth, this.setting));
        this.addFooter(Button.builder(Component.translatable("controls.reset"), _ -> {
            this.setting.set(this.setting.defaultValue());
            this.rebuildWidgets();
        }).build(), Button.builder(Component.translatable("gui.done"), _ -> this.onClose()).build());
    }

    @Override
    public void extractRenderState(final @NonNull GuiGraphicsExtractor graphics) {
        final int mouseX = graphics.mouseX();
        final int mouseY = graphics.mouseY();
        final float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);
        this.renderScreenTitle(graphics);
    }

    private static final class FractionSlider extends AbstractSliderButton {
        private final FractionSetting setting;

        private FractionSlider(final int x, final int y, final int width, final FractionSetting setting) {
            super(x, y, width, 20, Component.empty(), setting.value());
            this.setting = setting;
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable("options.generic_value", this.setting.name(), this.setting.percentage()));
        }

        @Override
        protected void applyValue() { this.setting.set((float) this.value); }
    }
}
