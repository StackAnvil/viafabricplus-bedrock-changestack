/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.protocol.model.SkinData;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;

/** Reads the face frames sent alongside a persona's separate face geometry. */
final class BedrockPersonaFaceAnimation {

    private static final long FRAME_DURATION_MS = 100;
    private static final long BLINK_PERIOD_MS = 4_000;

    private final BufferedImage image;
    private final int width;
    private final int height;
    private final int frameCount;
    private final boolean vertical;
    private final int expression;
    private int currentFrame;

    BedrockPersonaFaceAnimation(final SkinData.AnimationData animation, final BedrockGeometryModel model) {
        this.image = animation.image();
        this.width = (int) model.getTextureSize().getX();
        this.height = (int) model.getTextureSize().getY();
        this.expression = animation.expression();
        final int declaredFrames = (int) animation.frames();
        if (this.image == null || this.width <= 0 || this.height <= 0 || declaredFrames < 1
            || declaredFrames != animation.frames()) {
            throw new IllegalArgumentException("Invalid Bedrock face animation");
        }
        if (this.image.getWidth() == this.width && this.image.getHeight() == this.height) {
            this.frameCount = 1;
            this.vertical = true;
        } else if (this.image.getWidth() == this.width && this.image.getHeight() == this.height * declaredFrames) {
            this.frameCount = declaredFrames;
            this.vertical = true;
        } else if (this.image.getWidth() == this.width * declaredFrames && this.image.getHeight() == this.height) {
            this.frameCount = declaredFrames;
            this.vertical = false;
        } else {
            throw new IllegalArgumentException("Face frames do not match persona geometry texture size");
        }
    }

    BufferedImage frame(final int index) {
        if (index < 0 || index >= this.frameCount) {
            throw new IllegalArgumentException("Invalid face frame index");
        }
        return this.image.getSubimage(this.vertical ? 0 : index * this.width,
            this.vertical ? index * this.height : 0, this.width, this.height);
    }

    void update(final Identifier textureId, final long nowMillis) {
        if (this.frameCount == 1) {
            return;
        }
        final int next = this.expression == 1
            ? nowMillis % BLINK_PERIOD_MS < (long) (this.frameCount - 1) * FRAME_DURATION_MS
                ? 1 + (int) (nowMillis % BLINK_PERIOD_MS / FRAME_DURATION_MS) : 0
            : (int) (nowMillis / FRAME_DURATION_MS % this.frameCount);
        if (next == this.currentFrame) {
            return;
        }
        final DynamicTexture texture = (DynamicTexture) Minecraft.getInstance().getTextureManager().getTexture(textureId);
        final NativeImage pixels = texture.getPixels();
        final BufferedImage frame = this.frame(next);
        for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
                final int argb = frame.getRGB(x, y);
                pixels.setPixelABGR(x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >>> 16) & 0xFF));
            }
        }
        texture.upload();
        this.currentFrame = next;
    }

}
