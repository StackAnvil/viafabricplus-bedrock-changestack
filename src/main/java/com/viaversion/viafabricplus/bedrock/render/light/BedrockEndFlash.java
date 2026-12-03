/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.light;

import java.util.function.DoubleSupplier;

/**
 * The classic End flash schedule of Bedrock 1.26.60.5. The End dimension tick (0x14716c8b0) advances the state
 * that the End dimension constructor (0x14717cb40) allocates; the intensity getter is vfunc 0x14716ff20.
 */
public final class BedrockEndFlash {
    static final float MIN_FLASH_SECONDS = 1F;
    static final float MAX_FLASH_SECONDS = 5F;
    static final float MIN_PAUSE_SECONDS = 3F;
    static final float MAX_PAUSE_SECONDS = 10F;
    static final float DRAGON_DIVISOR = 3F;
    private static final float TICKS_PER_SECOND = 20F;

    private final DoubleSupplier random;
    private float flashTicks;
    private float flashSeconds;
    private float pauseTicks;
    private float pauseSeconds;
    private float intensity;

    public BedrockEndFlash(final DoubleSupplier random) {
        this.random = random;
        // The constructor draws the first pause length before the first flash length.
        this.pauseSeconds = this.between(MIN_PAUSE_SECONDS, MAX_PAUSE_SECONDS);
        this.flashSeconds = this.between(MIN_FLASH_SECONDS, MAX_FLASH_SECONDS);
    }

    /**
     * Advances one dimension tick. When a pause ends, the native tick also draws two angles. Only the Vibrant Visuals
     * End light direction (0x145376690 through 0x1453b71d0) reads them; the classic sky draws no flash quad.
     */
    public void tick() {
        if (this.pauseTicks == 0F) {
            this.flashTicks++;
            // The classic renderer uses the sine branch; the other curve belongs to Vibrant Visuals (service +0x230).
            this.intensity = (float) Math.sin(Math.PI * (this.flashTicks / (this.flashSeconds * TICKS_PER_SECOND)));
            if (this.flashTicks >= this.flashSeconds * TICKS_PER_SECOND) {
                this.intensity = 0F;
                this.flashSeconds = this.between(MIN_FLASH_SECONDS, MAX_FLASH_SECONDS);
                this.pauseTicks++;
            }
            return;
        }
        this.pauseTicks++;
        if (this.pauseTicks < this.pauseSeconds * TICKS_PER_SECOND) return;
        this.pauseTicks = 0F;
        this.flashTicks = 0F;
        this.pauseSeconds = this.between(MIN_PAUSE_SECONDS, MAX_PAUSE_SECONDS);
    }

    /**
     * Returns the current intensity. The getter divides it by three while a living Ender Dragon is in the
     * dimension, and it does not interpolate between ticks.
     */
    public float intensity(final boolean dragon) {
        return dragon ? this.intensity / DRAGON_DIVISOR : this.intensity;
    }

    private float between(final float min, final float max) {
        return (float) ((max - min) * this.random.getAsDouble() + min);
    }
}
