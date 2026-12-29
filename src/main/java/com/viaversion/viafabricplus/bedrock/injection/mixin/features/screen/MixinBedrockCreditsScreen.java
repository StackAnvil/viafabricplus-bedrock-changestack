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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.injection.access.core.IConnection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.network.chat.Component;
import net.raphimc.viabedrock.protocol.storage.EntityTracker;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

@Mixin(WinScreen.class)
public abstract class MixinBedrockCreditsScreen extends Screen {

    @Unique
    private Button bedrockSkip;

    protected MixinBedrockCreditsScreen(final Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void addBedrockSkipButton(final CallbackInfo ci) {
        this.bedrockSkip = null;
        final var listener = this.minecraft.getConnection();
        if (listener == null || !(listener.getConnection() instanceof IConnection connection)) return;
        final var user = connection.viaFabricPlus$getUserConnection();
        if (user == null) return;
        final var entities = user.get(EntityTracker.class);
        final var player = entities == null ? null : entities.getClientPlayer();
        if (player == null || !player.showingCredits()) return;

        final var packs = user.get(ResourcePackStorage.class);
        if (packs == null) return;
        final String locale = Locale.forLanguageTag(this.minecraft.options.languageCode.replace('_', '-')).toString();
        final var label = Component.literal(packs.resources().language(locale).translate("credits.skip"));
        final int width = Math.min(this.width - 8, this.font.width(label) + 12);
        this.bedrockSkip = this.addWidget(Button.builder(label, _ -> this.onClose())
                .bounds(this.width - width - 4, this.height - 24, width, 20).build());
    }

    // WinScreen draws its vignette after ordinary widgets.
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void drawBedrockSkipButton(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if (this.bedrockSkip != null) this.bedrockSkip.extractRenderState(graphics);
    }

}
