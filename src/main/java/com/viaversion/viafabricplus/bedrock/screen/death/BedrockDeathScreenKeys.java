/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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
