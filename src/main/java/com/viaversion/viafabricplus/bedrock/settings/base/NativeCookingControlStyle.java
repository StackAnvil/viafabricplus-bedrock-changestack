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
import net.minecraft.network.chat.Component;

/** Explicit interaction preference; Java mouse events do not identify a touchscreen. */
public enum NativeCookingControlStyle implements EnumSetting.EnumValue {
    MOUSE_AND_KEYBOARD(1, "mouse"), TOUCH(2, "touch");

    private final int inputMode;
    private final String key;

    NativeCookingControlStyle(final int inputMode, final String key) {
        this.inputMode = inputMode;
        this.key = key;
    }

    public int inputMode() { return this.inputMode; }

    @Override public Component component() {
        return Component.translatable("bedrock_settings.viafabricplus.native_cooking_controls." + this.key);
    }
}
