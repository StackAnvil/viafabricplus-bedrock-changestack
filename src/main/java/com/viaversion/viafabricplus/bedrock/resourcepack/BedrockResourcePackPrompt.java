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

package com.viaversion.viafabricplus.bedrock.resourcepack;

import java.util.List;
import java.util.Locale;
import net.raphimc.viabedrock.protocol.provider.ResourcePackDownloadProvider.Choice;
import net.raphimc.viabedrock.protocol.provider.ResourcePackDownloadProvider.Offer;

/**
 * The Bedrock "Download Resource Packs?" dialog. Bedrock 1.26.60.5 ui/progress_screen.json defines one popup per
 * case, each with fixed buttons. The optional popup has no Leave button.
 */
public enum BedrockResourcePackPrompt {
    SERVER_REQUIRED("serverRequired", List.of(Choice.DOWNLOAD_ALL, Choice.LEAVE)),
    OPTIONAL_AND_REQUIRED("optionalAndRequired", List.of(Choice.DOWNLOAD_ALL, Choice.DOWNLOAD_REQUIRED, Choice.LEAVE)),
    OPTIONAL("optional", List.of(Choice.DOWNLOAD_ALL, Choice.DOWNLOAD_NONE)),
    REQUIRED("required", List.of(Choice.DOWNLOAD_REQUIRED, Choice.LEAVE));

    private final String message;
    private final List<Choice> buttons;

    BedrockResourcePackPrompt(final String message, final List<Choice> buttons) {
        this.message = message;
        this.buttons = buttons;
    }

    public static BedrockResourcePackPrompt of(final Offer offer) {
        if (offer.serverRequired()) {
            return SERVER_REQUIRED;
        }
        if (offer.hasRequired()) {
            return offer.hasOptional() ? OPTIONAL_AND_REQUIRED : REQUIRED;
        }
        return OPTIONAL;
    }

    public String messageKey() {
        return "bedrock_resource_packs.viafabricplus.message." + this.message;
    }

    public List<Choice> buttons() {
        return this.buttons;
    }

    /** The dialog names download sizes. Bedrock's own size format is not known, so this uses one decimal of MiB. */
    public static String formatSize(final long bytes) {
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
