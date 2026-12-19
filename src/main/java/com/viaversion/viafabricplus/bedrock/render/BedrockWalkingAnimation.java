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

package com.viaversion.viafabricplus.bedrock.render;

/** Native walking distance, independent of Java's local hand bob and limb swing. */
public final class BedrockWalkingAnimation {
    final BedrockViewBobbing viewBobbing = new BedrockViewBobbing();
    private float distance;
    private float previousDistance;

    public void tick(final float deltaX, final float deltaZ) {
        this.previousDistance = this.distance;
        this.distance += (float) Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }

    public void tickView(final float velocityX, final float velocityY, final float velocityZ, final boolean onGround,
                         final boolean swimming, final boolean alive, final boolean riding) {
        this.viewBobbing.tick(velocityX, velocityY, velocityZ, onGround, swimming, alive, riding);
    }

    public float sample(final float frameAlpha) {
        return sample(this.distance, this.previousDistance, frameAlpha);
    }

    static float sample(final float distance, final float previousDistance, final float frameAlpha) {
        return (distance + frameAlpha * (distance - previousDistance)) * 0.6F;
    }

    public interface Provider {
        BedrockWalkingAnimation bedrockWalkingAnimation();
    }
}
