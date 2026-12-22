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

import com.mojang.blaze3d.platform.NativeImage;
import com.viaversion.viaversion.libs.gson.JsonObject;

import net.minecraft.client.Minecraft;
import com.viaversion.viafabricplus.bedrock.render.BedrockDynamicTexture;
import com.viaversion.viaversion.libs.gson.JsonPrimitive;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.protocol.model.SkinData;

import net.pistonmaster.cubeconverter.model.impl.bedrock.BedrockGeometryModel;

import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.function.DoubleSupplier;
import java.util.random.RandomGenerator;

/** Uploads frames for the separate animated surfaces in a Bedrock skin. */
final class BedrockSkinAnimation {

    private static final int FRAMES_PER_SECOND = 7;

    private final BufferedImage image;
    private final int width;
    private final int height;
    private final int frameCount;
    private final boolean vertical;
    private final boolean blinkingExpression;
    private final DoubleSupplier random;
    private BlinkState blinkState = BlinkState.DEFAULT;
    private float lastBlinkTime;
    private float returnFromBlink;
    private float lastSampleTime = Float.NaN;
    private boolean blinking;
    private int currentFrame;

    BedrockSkinAnimation(final SkinData.AnimationData animation, final BedrockGeometryModel model) {
        this(animation, model, RandomGenerator.getDefault()::nextDouble);
    }

    BedrockSkinAnimation(
            final SkinData.AnimationData animation,
            final BedrockGeometryModel model,
            final DoubleSupplier random) {
        this.random = Objects.requireNonNull(random);
        this.image = animation.image();
        this.width = (int) model.textureSize().getX();
        this.height = (int) model.textureSize().getY();
        this.blinkingExpression = animation.type() == 1 && animation.expression() == 1;
        final int declaredFrames = (int) animation.frames();
        if (this.image == null
                || this.width <= 0
                || this.height <= 0
                || declaredFrames < 1
                || declaredFrames > 256
                || declaredFrames != animation.frames()
                || this.width > 1024
                || this.height > 1024
                || (long) this.image.getWidth() * this.image.getHeight() > 4 * 1024 * 1024) {
            throw new IllegalArgumentException("Invalid Bedrock skin animation");
        }
        if (declaredFrames == 1
                && this.image.getWidth() == this.width
                && this.image.getHeight() == this.height) {
            this.frameCount = 1;
            this.vertical = true;
        } else if (this.image.getWidth() == this.width
                && this.image.getHeight() == this.height * declaredFrames) {
            this.frameCount = declaredFrames;
            this.vertical = true;
        } else if (this.image.getWidth() == this.width * declaredFrames
                && this.image.getHeight() == this.height) {
            this.frameCount = declaredFrames;
            this.vertical = false;
        } else {
            throw new IllegalArgumentException(
                    "Animation frames do not match geometry texture size");
        }
    }

    static void normalizeGeometry(final JsonObject model, final SkinData.AnimationData animation) {
        final JsonObject description = model.getAsJsonObject("description");
        final int width = description.get("texture_width").getAsInt();
        final int height = description.get("texture_height").getAsInt();
        final BufferedImage image = animation.image();
        final int frames = (int) animation.frames();
        if (image == null
                || frames < 1
                || frames > 256
                || frames != animation.frames()
                || width < 1
                || height < 1) {
            throw new IllegalArgumentException("Invalid animated geometry texture");
        }
        if (frames == 1 || image.getWidth() != width || image.getHeight() != height) {
            return;
        }
        final int nominalSize = animation.type() == 3 ? 128 : 32;
        final boolean horizontal = height == nominalSize && width == nominalSize * frames;
        final int frameWidth = horizontal ? width / frames : width;
        final int frameHeight = horizontal ? height : height / frames;
        if ((!horizontal && height % frames != 0) || frameHeight < 1) {
            throw new IllegalArgumentException("Animation strip does not contain complete frames");
        }
        description.addProperty("texture_width", frameWidth);
        description.addProperty("texture_height", frameHeight);
        for (final var element : model.getAsJsonArray("bones")) {
            final JsonObject bone = element.getAsJsonObject();
            if (!bone.has("poly_mesh")) {
                continue;
            }
            final JsonObject mesh = bone.getAsJsonObject("poly_mesh");
            final boolean normalized =
                    mesh.has("normalized_uvs") && mesh.get("normalized_uvs").getAsBoolean();
            for (final var entry : mesh.getAsJsonArray("uvs")) {
                final var uv = entry.getAsJsonArray();
                if (normalized) {
                    uv.set(
                            0,
                            new JsonPrimitive(
                                    uv.get(0).getAsFloat() * width / frameWidth));
                    uv.set(
                            1,
                            new JsonPrimitive(
                                    1F - (1F - uv.get(1).getAsFloat()) * height / frameHeight));
                } else {
                    uv.set(
                            1,
                            new JsonPrimitive(
                                    uv.get(1).getAsFloat() - height + frameHeight));
                }
            }
        }
    }

    int frameIndex(final float lifeTimeSeconds) {
        if (!Float.isFinite(lifeTimeSeconds)) {
            throw new IllegalArgumentException("Invalid skin animation lifetime");
        }
        final float lifeTime = Math.max(0, lifeTimeSeconds);
        if (!this.blinkingExpression) {
            return (int) (Math.floor(lifeTime * FRAMES_PER_SECOND) % this.frameCount);
        }
        if (lifeTime < this.lastSampleTime) {
            this.blinkState = BlinkState.DEFAULT;
            this.blinking = false;
        }
        if (lifeTime != this.lastSampleTime) {
            // Bedrock 1.26.51.1's persona blink controller evaluates one state per frame.
            // Its random threshold is sampled on every open-state evaluation.
            switch (this.blinkState) {
                case DEFAULT -> {
                    this.blinking = false;
                    this.lastBlinkTime = lifeTime;
                    if (lifeTime != 0) this.blinkState = BlinkState.OPEN;
                }
                case OPEN -> {
                    this.blinking = false;
                    this.returnFromBlink = lifeTime + (float) (this.random.getAsDouble() * 0.2);
                    if (lifeTime
                            > this.lastBlinkTime + (float) (3 + this.random.getAsDouble() * 37)) {
                        this.blinkState = BlinkState.BLINK;
                    }
                }
                case BLINK -> {
                    this.blinking = true;
                    this.lastBlinkTime = lifeTime;
                    // This controller's blink state has no animations to await.
                    if (lifeTime > this.returnFromBlink) this.blinkState = BlinkState.OPEN;
                }
            }
            this.lastSampleTime = lifeTime;
        }
        return this.blinking ? this.frameCount / 2 : 0;
    }

    private enum BlinkState {
        DEFAULT,
        OPEN,
        BLINK
    }

    BufferedImage frame(final int index) {
        if (index < 0 || index >= this.frameCount) {
            throw new IllegalArgumentException("Invalid animation frame index");
        }
        return this.image.getSubimage(
                this.vertical ? 0 : index * this.width,
                this.vertical ? index * this.height : 0,
                this.width,
                this.height);
    }

    void update(final Identifier textureId, final float lifeTimeSeconds) {
        if (this.frameCount == 1) {
            return;
        }
        final int next = this.frameIndex(lifeTimeSeconds);
        if (next == this.currentFrame) {
            return;
        }
        final BedrockDynamicTexture texture =
                (BedrockDynamicTexture) Minecraft.getInstance().getTextureManager().getTexture(textureId);
        final NativeImage pixels = texture.getPixels();
        final BufferedImage frame = this.frame(next);
        for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
                final int argb = frame.getRGB(x, y);
                pixels.setPixelABGR(
                        x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >>> 16) & 0xFF));
            }
        }
        texture.upload();
        this.currentFrame = next;
    }
}
