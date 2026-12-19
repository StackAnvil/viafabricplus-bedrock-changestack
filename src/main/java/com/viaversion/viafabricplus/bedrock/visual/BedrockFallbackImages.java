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

package com.viaversion.viafabricplus.bedrock.visual;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Client-derived images used only when content does not provide one. */
public final class BedrockFallbackImages {

    private static final String RESOURCE_ROOT = "/assets/viafabricplus-bedrock/fallback/";

    private BedrockFallbackImages() {
    }

    public static boolean drawRealmPreview(final GuiGraphicsExtractor graphics,
                                           final int x, final int y, final int width, final int height) {
        return BedrockImageCache.drawBundled(graphics, RESOURCE_ROOT + "Realms_Default_Thumbnail_3840.jpg",
            x, y, width, height)
            || BedrockImageCache.drawBundled(graphics, RESOURCE_ROOT + "realms_default_image.jpg",
                x, y, width, height);
    }

    public static boolean drawAchievementIcon(final GuiGraphicsExtractor graphics,
                                              final int x, final int y, final int size) {
        return BedrockImageCache.drawBundled(graphics, RESOURCE_ROOT + "achievements@0.5x.icon.png",
            x, y, size, size);
    }

}
