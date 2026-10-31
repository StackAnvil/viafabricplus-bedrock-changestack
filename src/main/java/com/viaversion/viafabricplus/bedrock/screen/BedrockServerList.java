/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.screen.impl.realms.BedrockRealmsScreen;


import com.viaversion.viafabricplus.screen.base.VFPScreen;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Bedrock destinations that open a server browser before connecting. */
public enum BedrockServerList {

    REALMS(BedrockRealmsScreen.TITLE, true, BedrockRealmsScreen::new),
    LAN(Component.translatable("bedrock_lan.viafabricplus.button"), false, BedrockLanScreen::new),
    FEATURED(Component.translatable("bedrock_servers.viafabricplus.button"), false, BedrockServersScreen::new);

    private final Component title;
    private final boolean requiresAccount;
    private final Supplier<? extends VFPScreen> screen;

    BedrockServerList(final Component title, final boolean requiresAccount, final Supplier<? extends VFPScreen> screen) {
        this.title = title;
        this.requiresAccount = requiresAccount;
        this.screen = screen;
    }

    public Button createButton(final Screen parent, final boolean accountPresent, final boolean connected) {
        final Button.Builder builder = Button.builder(this.title, _ -> this.screen.get().open(parent));
        if (this.requiresAccount && !accountPresent) {
            builder.tooltip(Tooltip.create(Component.translatable("bedrock_realms.viafabricplus.warning")));
        }
        final Button button = builder.build();
        button.active = !connected && (!this.requiresAccount || accountPresent);
        return button;
    }

}
