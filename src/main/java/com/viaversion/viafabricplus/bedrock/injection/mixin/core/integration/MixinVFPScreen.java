/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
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

package com.viaversion.viafabricplus.bedrock.injection.mixin.core.integration;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.BedrockFriendsScreen;
import com.viaversion.viafabricplus.bedrock.screen.BedrockServerList;
import com.viaversion.viafabricplus.screen.base.VFPScreen;
import com.viaversion.viafabricplus.screen.impl.ViaFabricPlusScreen;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = VFPScreen.class, remap = false)
public abstract class MixinVFPScreen {

    @ModifyVariable(method = "addFooter", at = @At("HEAD"), argsOnly = true)
    private Button[] addBedrockWorldButtons(final Button[] buttons) {
        if (!((Object) this instanceof ViaFabricPlusScreen)) {
            return buttons;
        }

        final Screen parent = (Screen) (Object) this;
        final boolean accountPresent = ViaFabricPlusBedrock.impl().account().get() != null; // Only check for presence, later validate
        final boolean connected = Minecraft.getInstance().getConnection() != null;
        final Button realms = BedrockServerList.REALMS.createButton(parent, accountPresent, connected);
        final Button lan = BedrockServerList.LAN.createButton(parent, accountPresent, connected);
        final Button servers = BedrockServerList.FEATURED.createButton(parent, accountPresent, connected);

        final Button.Builder friendsBuilder = Button.builder(BedrockFriendsScreen.TITLE, _ -> new BedrockFriendsScreen().open(parent));
        if (!accountPresent) {
            friendsBuilder.tooltip(Tooltip.create(Component.translatable("bedrock_realms.viafabricplus.warning")));
        }
        final Button friends = friendsBuilder.build();
        friends.active = accountPresent;

        final Button[] result = Arrays.copyOf(buttons, buttons.length + 4);
        result[buttons.length] = realms;
        result[buttons.length + 1] = friends;
        result[buttons.length + 2] = lan;
        result[buttons.length + 3] = servers;
        return result;
    }

}
