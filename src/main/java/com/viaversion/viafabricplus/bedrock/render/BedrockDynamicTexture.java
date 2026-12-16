/*
 * Copyright (c) ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.ExternalTextureProvider.ExternalTexture;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** Keeps the CPU copy for animated skins, glyph uploads and emissive masks. */
public final class BedrockDynamicTexture implements TextureProvider<ExternalTexture, BedrockDynamicTexture>, TextureHandle, AutoCloseable {
    private final NativeImage pixels;
    private final TextureResources resources;
    private long generation;
    private int handles;
    private boolean closed;

    public BedrockDynamicTexture(final Supplier<String> name, final NativeImage pixels) {
        this.pixels = pixels;
        this.resources = TextureResources.from2dImage(name, pixels);
    }

    public BedrockDynamicTexture(final String name, final int width, final int height, final boolean clear) {
        this(() -> name, new NativeImage(width, height, clear));
    }

    public NativeImage getPixels() { return this.pixels; }
    public GpuTexture getTexture() { return this.resources.texture(); }
    public long uploadGeneration() { return this.generation; }

    public void upload() {
        this.pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), getTexture());
        this.generation++;
    }

    @Override public GpuTextureView textureView() { return this.resources.textureView(); }
    @Override public GpuSampler sampler() { return this.resources.sampler(); }
    @Override public ExternalTexture prepareState(final ResourceManager manager, final Identifier id) { return new ExternalTexture(this); }
    @Override public ExternalTexture missingState() { return new ExternalTexture(this); }

    @Override
    public BedrockDynamicTexture createTexture(final ExternalTexture state, final Identifier id) {
        this.handles++;
        return this;
    }

    @Override
    public void dumpContents(final Identifier id, final Path path, final BedrockDynamicTexture texture) {
        this.resources.dumpContents(id, path);
    }

    @Override
    public void releaseTexture(final BedrockDynamicTexture texture) {
        if (--this.handles == 0) close();
    }

    @Override
    public void close() {
        if (this.closed) return;
        this.closed = true;
        this.resources.close();
        this.pixels.close();
    }
}
