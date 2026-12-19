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

package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Keeps unsupported dedicated item renderers in one coherent hand and camera path. */
final class BedrockFirstPersonItemRendering {
    private BedrockFirstPersonItemRendering() {}

    static boolean usesJavaRenderer(final ItemStack main, final ItemStack off, final ItemStack active) {
        return main.is(Items.FILLED_MAP) || off.is(Items.FILLED_MAP) || active.is(Items.CROSSBOW);
    }

    static int animationFrame(final ItemStack stack, final boolean using, final float useTicks) {
        if (stack.is(Items.BOW)) {
            // Bedrock's authored bow stages split its ten-tick visual charge in half.
            if (!using) return 0;
            if (useTicks >= 10F) return 3;
            return useTicks >= 5F ? 2 : 1;
        }
        if (!stack.is(Items.CROSSBOW)) return 0;
        final var projectiles = stack.get(DataComponents.CHARGED_PROJECTILES);
        if (projectiles == null || projectiles.isEmpty()) return 0;
        // The target-native crossbow controller's array stores arrow and rocket at4 and5.
        return projectiles.contains(Items.FIREWORK_ROCKET) ? 5 : 4;
    }
}
