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
