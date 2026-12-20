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

package com.viaversion.viafabricplus.bedrock.hud;

import java.util.ArrayDeque;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import org.joml.Matrix3f;
import org.joml.Matrix3x2f;

public final class BedrockScreenEffects {

    public static final BedrockScreenEffects HUD = new BedrockScreenEffects();

    private static final int DURATION = 40;
    private final ArrayDeque<Integer> queue = new ArrayDeque<>();
    private int age;

    public void enqueue(final int id) {
        this.queue.addLast(id);
    }

    public void tick() {
        // Even an unknown effect occupies its full slot before the next icon.
        if (!this.queue.isEmpty() && ++this.age == DURATION) {
            this.queue.removeFirst();
            this.age = 0;
        }
    }

    public void clear() {
        this.queue.clear();
        this.age = 0;
    }

    Integer current() {
        return this.queue.peekFirst();
    }

    public void draw(final GuiGraphicsExtractor graphics) {
        final Integer id = this.current();
        if (id == null) return;
        final String effect = BedrockProtocol.MAPPINGS.getBedrockEffects().inverse().get(id);
        if (effect == null) return;
        final var image = BedrockLocatorBar.IMAGES.image("textures/ui/" + effect.substring(effect.indexOf(':') + 1) + "_effect");
        if (image == null) return;

        final float progress = (this.age + graphics.deltaTracker().getGameTimeDeltaPartialTick(false)) / DURATION;
        final var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(graphics.guiWidth() * 0.5F, graphics.guiHeight() * 0.5F);
            pose.mul(projection(progress, graphics.guiWidth(), graphics.guiHeight()));
            image.draw(graphics, -0.5F, -0.75F, 1, 1, -1);
        } finally {
            pose.popMatrix();
        }
    }

    static Matrix3x2f projection(final float t, final int width, final int height) {
        final float square = t * t;
        final float cube = square * t;
        final float phase = 10.25F * cube * square - 24.95F * square * square + 25.5F * cube - 13.8F * square + 4 * t;
        final float wave = Mth.sin(phase * Mth.PI);
        // The native pivot is three quarters down the icon. Fit its tilted top corners
        // inside small Java viewports without changing the relative size during a spin.
        final float fit = Math.min(1F, Math.min(width, height) / (225F * 1.62F));
        final float size = fit * (50 + 175 * wave);
        final float tilt = Mth.cos(t * 8) * 6 * Mth.DEG_TO_RAD;
        final var rotation = new Matrix3f().rotationY(Math.abs(wave) * 720 * Mth.DEG_TO_RAD).rotateX(tilt).rotateZ(tilt);
        // Project the rotating quad onto the GUI plane, with positive Y pointing down.
        return new Matrix3x2f(rotation.m00(), -rotation.m01(), -rotation.m10(), rotation.m11(), 0, 0).scale(size);
    }
}
