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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.raphimc.viabedrock.protocol.storage.EntityTracker;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MixinBedrockTickingAreaProgress {

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"), require = 1)
    private void showTickingAreaProgress(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if (!((Object) this instanceof LevelLoadingScreen)) return;
        final var client = Minecraft.getInstance();
        if (client.getConnection() == null || !(client.getConnection().getConnection() instanceof IConnection connection)) return;
        final var user = connection.viaFabricPlus$getUserConnection();
        if (user == null) return;
        final var entities = user.get(EntityTracker.class);
        final var player = entities == null ? null : entities.getClientPlayer();
        if (player == null || !player.isWaitingForTickingAreas()) return;

        final var packs = user.get(ResourcePackStorage.class);
        final String key = "progressScreen.message.waitingForTickingAreas";
        final String label = packs == null ? key : packs.getTexts().translate(key);
        graphics.centeredText(client.font, key.equals(label) ? "Loading Ticking Areas" : label,
                graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 32, -1);
    }
}
