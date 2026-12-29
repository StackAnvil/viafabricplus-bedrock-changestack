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

package com.viaversion.viafabricplus.bedrock.hud;

import net.pistonmaster.stackanvil.hud.LocatorBarProjection;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Only replace the two sprites. Java still handles item positions, cooldowns, offhand and input. */
public final class BedrockHotbar {
    private static final LocatorBarImages IMAGES = new LocatorBarImages();
    private static final Identifier BAR = Identifier.withDefaultNamespace("hud/hotbar");
    private static final Identifier SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection");
    private static final String[] SLOTS = new String[9];

    static {
        for (int i = 0; i < SLOTS.length; i++) SLOTS[i] = "textures/ui/hotbar_" + i;
    }

    private BedrockHotbar() {}

    public static boolean draw(final GuiGraphicsExtractor graphics, final Identifier sprite, final int x, final int y) {
        if (SELECTION.equals(sprite)) {
            final var image = IMAGES.image("textures/ui/selected_hotbar_slot");
            if (image == null) return false;
            image.draw(graphics, x, y, 24, 24, -1);
            return true;
        }
        if (!BAR.equals(sprite)) return false;
        final var start = IMAGES.image("textures/ui/hotbar_start_cap");
        final var end = IMAGES.image("textures/ui/hotbar_end_cap");
        if (start == null || end == null) return false;
        final var slots = new LocatorBarImages.Image[SLOTS.length];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = IMAGES.image(SLOTS[i]);
            if (slots[i] == null) return false;
        }
        final int capColor = LocatorBarProjection.alpha(-1, .65F);
        start.draw(graphics, x, y, 1, 22, capColor);
        for (int i = 0; i < slots.length; i++) slots[i].draw(graphics, x + 1 + i * 20, y, 20, 22, -1);
        end.draw(graphics, x + 181, y, 1, 22, capColor);
        return true;
    }

    public static void clear() { IMAGES.clear(); }
}
