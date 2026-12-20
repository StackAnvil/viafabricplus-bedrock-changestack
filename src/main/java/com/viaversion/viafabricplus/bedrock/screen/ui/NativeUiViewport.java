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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.settings.base.NativeUiScale;
import net.minecraft.client.Minecraft;

/** Java GUI units by default, with optional Bedrock desktop scaling. */
public record NativeUiViewport(int width, int height, int scale, float renderScale,
                               double inputScaleX, double inputScaleY) {
    /** Explicit drawing-only viewports have uniform input units without host-window rounding. */
    public NativeUiViewport(final int width, final int height, final int scale, final float renderScale) {
        this(width, height, scale, renderScale, 1D / renderScale, 1D / renderScale);
    }

    public static NativeUiViewport desktop(final int width, final int height, final int offset, final int javaScale) {
        if (width < 1 || height < 1 || javaScale < 1)
            throw new IllegalArgumentException("Invalid native UI viewport");
        return desktop(width, height, offset, javaScale, Math.ceilDiv(width, javaScale), Math.ceilDiv(height, javaScale));
    }

    private static NativeUiViewport desktop(final int width, final int height, final int offset, final int javaScale,
                                            final int inputWidth, final int inputHeight) {
        if (width < 1 || height < 1 || javaScale < 1 || inputWidth < 1 || inputHeight < 1)
            throw new IllegalArgumentException("Invalid native UI viewport");
        // Target AppPlatform desktop type 0: minimum viewport 376 x 250, scale table 1..8.
        final int maximum = Math.clamp(Math.min(width / 376, height / 250), 1, 8);
        final int minimum = (maximum + 1) / 2;
        final int scale = maximum + Math.clamp(offset, minimum - maximum, 0);
        return new NativeUiViewport(Math.ceilDiv(width, scale), Math.ceilDiv(height, scale), scale,
            (float) scale / javaScale, (double) width / inputWidth / scale, (double) height / inputHeight / scale);
    }

    private static final ScopedValue<NativeUiViewport> HUD = ScopedValue.newInstance();

    /** Layout, glyph snapping and scissor bounds must use the same scale for the entire HUD draw. */
    public static ScopedValue.Carrier hud() {
        final var window = Minecraft.getInstance().getWindow();
        return ScopedValue.where(HUD, new NativeUiViewport(window.getGuiScaledWidth(), window.getGuiScaledHeight(),
            window.getGuiScale(), 1F));
    }

    public static NativeUiViewport current() {
        if (HUD.isBound()) return HUD.get();
        final var window = Minecraft.getInstance().getWindow();
        final var preference = ViaFabricPlusBedrock.impl().settings().nativeUiScale().value();
        if (preference == NativeUiScale.DEFAULT)
            return new NativeUiViewport(window.getGuiScaledWidth(), window.getGuiScaledHeight(), window.getGuiScale(), 1F);
        return desktop(window.getWidth(), window.getHeight(), preference.offset(), window.getGuiScale(),
            window.getGuiScaledWidth(), window.getGuiScaledHeight());
    }

    public double pointerX(final double javaCoordinate) { return javaCoordinate * this.inputScaleX; }
    public double pointerY(final double javaCoordinate) { return javaCoordinate * this.inputScaleY; }
    public int pixel(final float nativeCoordinate) { return Math.round(nativeCoordinate * this.renderScale); }
}
