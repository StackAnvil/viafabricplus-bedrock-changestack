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

package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.settings.base.FeelPreset;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class FeelPresetScreen extends ConfirmScreen {
    private final Screen parent;
    private final Runnable cancel;

    public FeelPresetScreen(final Screen parent, final Consumer<FeelPreset> choose, final Runnable cancel) {
        super(bedrock -> choose.accept(bedrock ? FeelPreset.BEDROCK : FeelPreset.JAVA),
                Component.translatable("bedrock_settings.viafabricplus.feel_prompt.title"),
                Component.translatable("bedrock_settings.viafabricplus.feel_prompt.message"),
                Component.translatable("bedrock_settings.viafabricplus.feel_prompt.bedrock"),
                Component.translatable("bedrock_settings.viafabricplus.feel_prompt.java"));
        this.parent = parent;
        this.cancel = cancel;
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        // ConfirmScreen treats Escape as a click on the second button.
        if (!event.isEscape()) return super.keyPressed(event);
        this.onClose();
        return true;
    }

    @Override
    public void removed() {
        this.cancel.run();
        super.removed();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
