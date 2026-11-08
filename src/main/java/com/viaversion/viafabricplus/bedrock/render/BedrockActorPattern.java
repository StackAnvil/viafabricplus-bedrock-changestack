/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.client.renderer.DynamicGpuDataStorage;

/** Ordered native pattern inputs retained by one prepared draw. */
public record BedrockActorPattern(List<Layer> layers) implements DynamicGpuDataStorage.DynamicGpuData {
    public static final int MAX_LAYERS = 7;
    public static final int UNIFORM_SIZE = 16 + MAX_LAYERS * 32;

    public BedrockActorPattern {
        layers = List.copyOf(layers);
        if (layers.isEmpty() || layers.size() > MAX_LAYERS)
            throw new IllegalArgumentException("Native pattern draws require one base and at most six patterns");
    }

    @Override
    public void write(final ByteBuffer buffer) {
        final var builder = Std140Builder.intoBuffer(buffer).putVec4(this.layers.size(), 0F, 0F, 0F);
        for (int i = 0; i < MAX_LAYERS; i++) {
            final var layer = i < this.layers.size() ? this.layers.get(i) : Layer.EMPTY;
            builder.putVec4(layer.red, layer.green, layer.blue, layer.alpha);
        }
        for (int i = 0; i < MAX_LAYERS; i++) {
            final var layer = i < this.layers.size() ? this.layers.get(i) : Layer.EMPTY;
            builder.putVec4(layer.offsetU, layer.offsetV, layer.scaleU, layer.scaleV);
        }
    }

    public record Layer(float red, float green, float blue, float alpha,
                        float offsetU, float offsetV, float scaleU, float scaleV) {
        private static final Layer EMPTY = new Layer(0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F);
    }
}
