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

package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiInput;

/** Bedrock 1.26.60.5 reset callbacks use raw phases, independently of activation. */
final class NativeCookingReset {
    static final String TARGET = "button.container_reset_held";

    private NativeCookingReset() { }

    static boolean target(final int target) { return target == NativeUiInput.symbol(TARGET); }

    static Edge edge(final NativeUiInput.ButtonEvent event) {
        if (!target(event.target())) return Edge.NONE;
        if (event.phase() == 1) return Edge.EMPTY_SOURCE;
        return event.phase() == 0 && event.previous() != 1 ? Edge.COMPLETE : Edge.NONE;
    }

    enum Edge { NONE, EMPTY_SOURCE, COMPLETE }
}
