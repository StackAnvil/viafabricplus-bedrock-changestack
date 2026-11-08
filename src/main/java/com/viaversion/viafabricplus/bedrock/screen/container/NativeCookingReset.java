/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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
