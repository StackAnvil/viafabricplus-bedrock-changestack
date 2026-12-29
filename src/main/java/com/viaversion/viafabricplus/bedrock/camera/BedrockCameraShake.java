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

package com.viaversion.viafabricplus.bedrock.camera;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;

import net.pistonmaster.stackanvil.camera.CameraShakeState;
import net.pistonmaster.stackanvil.camera.CameraShakeTimeline;

/** Supplies the shared queue model with the rendering client's clock and preference. */
public final class BedrockCameraShake {
    private static final CameraShakeTimeline TIMELINE = new CameraShakeTimeline();
    private static long sequence = -1, updatedAt;

    private BedrockCameraShake() {}

    public static void accept(final CameraShakeState state) {
        if (state.sequence() <= sequence) return;
        advance();
        if (!enabled() || (state.command() != null && state.command().stop())) {
            TIMELINE.clear();
        } else if (state.command() != null && state.sequence() == sequence + 1
                && TIMELINE.snapshot().events().size() < CameraShakeState.MAX_EVENTS) {
            TIMELINE.apply(state.command(), state.snapshot().seed());
        } else {
            // A delayed client may still hold events that expired before the server added this one.
            TIMELINE.restore(state.snapshot());
            TIMELINE.advance(state.elapsed());
        }
        sequence = state.sequence();
    }

    public static CameraShakeTimeline advance() {
        final long now = System.nanoTime();
        TIMELINE.advance(updatedAt == 0 ? 0 : Math.max(0, (now - updatedAt) / 1_000_000_000D));
        updatedAt = now;
        return TIMELINE;
    }

    public static boolean enabled() {
        return ViaFabricPlusBedrock.impl().settings().allowCameraShake().isActive();
    }

    public static void clear() {
        TIMELINE.clear();
        sequence = -1;
        updatedAt = 0;
    }
}
