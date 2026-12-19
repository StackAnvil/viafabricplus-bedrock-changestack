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

package com.viaversion.viafabricplus.bedrock.screen.death;

/**
 * Native 1.26.60.5 releases held buttons for the death screen, and a key held through respawn does not act until it is
 * pressed again. Java restores physically held keys when the game takes the mouse back after a screen.
 */
public final class BedrockDeathScreenKeys {
    private static boolean released;

    private BedrockDeathScreenKeys() { }

    /** Records that a Bedrock death screen left the foreground. */
    public static void closed() {
        released = true;
    }

    /** True if this mouse grab may restore physically held keys. Only the grab after a death screen skips it. */
    public static boolean restoresHeldKeys() {
        final boolean restore = !released;
        released = false;
        return restore;
    }
}
