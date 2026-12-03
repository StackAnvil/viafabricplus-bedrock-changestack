/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

/**
 * The native stonecutter's recipe selection. A native 1.26.60.5 stonecutter selects the first recipe whenever its input
 * changes, shows that recipe's result, and reports index 0 to the server with {@code StonecutterSetRecipePacket}. Java's
 * stonecutter clears its selection on a new input, so the screen chooses the first option again through Java's button.
 */
public final class NativeStonecutterSelection {

    private NativeStonecutterSelection() {
    }

    /** The Java button that restores the native selection, or -1 when Java already holds one or nothing is offered. */
    public static int button(final int javaSelected, final int options) {
        return javaSelected < 0 && options > 0 ? 0 : -1;
    }

}
