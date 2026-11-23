/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

/** Gives the experience bar the slot for five seconds after the observed level or progress changes. */
final class LocatorBarExperience {
    private static final long DELAY_NANOS = 5_000_000_000L;
    private static final float EPSILON = Math.ulp(1F);

    private int level;
    private float progress;
    private long changed;
    private boolean recent;

    /** Native samples experience only when this check runs, so changes seen first in Creative count later. */
    boolean showsLocator(final long now, final boolean creative, final int level, final float progress) {
        if (creative) return true;
        if (level != this.level) {
            this.level = level;
            this.stamp(now);
        }
        if (Math.abs(this.progress - progress) > EPSILON) {
            this.progress = progress;
            this.stamp(now);
        }
        return !this.recent || now - this.changed > DELAY_NANOS;
    }

    private void stamp(final long now) {
        this.changed = now;
        this.recent = true;
    }

    void clear() {
        this.level = 0;
        this.progress = 0;
        this.recent = false;
    }
}
