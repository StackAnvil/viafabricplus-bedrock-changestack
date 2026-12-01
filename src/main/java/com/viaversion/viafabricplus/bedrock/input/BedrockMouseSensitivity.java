/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

/**
 * Turns the mouse sensitivity setting into Bedrock's camera speed.
 *
 * <p>Java turns {@code 1.2 * (0.6 * s + 0.2)^3} degrees per mouse count. Bedrock reads the same
 * zero to one setting through a nearly quadratic curve that turns faster for most values.</p>
 */
public final class BedrockMouseSensitivity {
    private BedrockMouseSensitivity() {}

    /** Degrees the native client turns per raw mouse count, fitted to measurements at 0, 0.25, 0.5, 0.75 and 1. */
    public static double degreesPerCount(final double sensitivity) {
        final double s = Math.clamp(sensitivity, 0.0D, 1.0D);
        return ((-0.01926283D * s + 0.32868924D) * s + 0.34532207D) * s + 0.0076274D;
    }

    /** Returns the Java sensitivity value whose cubic curve turns at the native rate for {@code sensitivity}. */
    public static double javaSensitivity(final double sensitivity) {
        return (Math.cbrt(degreesPerCount(sensitivity) / 1.2D) - 0.2D) / 0.6D;
    }
}
