/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.api.settings.base.EnumSetting;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.raphimc.viabedrock.protocol.provider.ResourcePackDownloadProvider.Choice;
import org.jspecify.annotations.Nullable;

/** What to do when a Bedrock server offers resource packs that are not cached yet. */
public enum ResourcePackDownloads implements EnumSetting.EnumValue {
    /** Shows the Bedrock download dialog. */
    ASK(null),
    ALL(Choice.DOWNLOAD_ALL),
    /** Skips optional packs. Packs that the server or an add-on requires still download. */
    REQUIRED(Choice.DOWNLOAD_REQUIRED);

    private final @Nullable Choice choice;

    ResourcePackDownloads(final @Nullable Choice choice) {
        this.choice = choice;
    }

    /** Returns null when the player should choose. */
    public @Nullable Choice choice() {
        return this.choice;
    }

    @Override
    public Component component() {
        return Component.translatable("bedrock_settings.viafabricplus.resource_pack_downloads." + name().toLowerCase(Locale.ROOT));
    }
}
