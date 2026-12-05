/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

/**
 * Java opens the ordinary crafting screen when the workbench container opens, but core publishes the authored workbench
 * only after its recipe collections settle a few ticks later. Each menu keeps the ordinary screen undrawn for a bounded
 * wait, so native presentation does not follow a Java frame; a presentation that never arrives restores the ordinary screen.
 */
final class NativeWorkbenchWait<M> {
    private final long limit;
    private M menu;
    private long start;

    NativeWorkbenchWait(final long limit) {
        this.limit = limit;
    }

    boolean hides(final M menu, final long now) {
        if (this.menu != menu) {
            this.menu = menu;
            this.start = now;
        }
        return now - this.start < this.limit;
    }
}
