/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

/** Native horizontal bearing and vertical camera angle, independent of GUI scale. */
final class LocatorBarProjection {
    private LocatorBarProjection() {}

    static float iconExtent(final float size) {
        // Native 1.26.51.1 sizes the quad independently of the source texture.
        return size * 5 + 2;
    }

    static Placement project(final double dx, final double dy, final double dz,
                             final float yaw, final float pitch, final float width,
                             final float barHeight, final float iconWidth, final float verticalFov) {
        if (!Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz)
                || !Float.isFinite(yaw) || !Float.isFinite(pitch) || !Float.isFinite(width)
                || !Float.isFinite(barHeight) || !Float.isFinite(iconWidth)
                || !Float.isFinite(verticalFov) || verticalFov <= 0 || verticalFov >= 180) return null;
        final float limit = (float) Math.toRadians(60);
        final float bearing = (float) Math.atan2(-dx, dz) - (float) Math.toRadians(yaw);
        final float angle = (float) Math.IEEEremainder(bearing, Math.PI * 2);
        if (Math.abs(angle) >= limit) return null;
        final double elevation = Math.atan2(dy, Math.hypot(dx, dz)) + Math.toRadians(pitch);
        final double threshold = Math.toRadians(verticalFov) * 0.5 * 0.85;
        final int arrow = elevation >= threshold ? 1 : elevation <= -threshold ? -1 : 0;
        return new Placement(angle / limit * (width - barHeight - iconWidth - 2) / 2, arrow);
    }

    record Placement(float offset, int arrow) {}
}
