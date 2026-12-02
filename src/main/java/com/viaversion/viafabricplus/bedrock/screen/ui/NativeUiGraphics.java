/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

/** Extracts native units into the shared Java GUI render state, including deferred tooltips. */
public final class NativeUiGraphics extends GuiGraphicsExtractor {
    /** GuiBookModelRenderer.getTranslateY: the model pivot's depth below the box top in GUI units. */
    private static final int JAVA_BOOK_PIVOT = 17;
    private final NativeUiViewport viewport;
    private final GuiGraphicsExtractor parent;

    public NativeUiGraphics(final Minecraft client, final GuiRenderState state, final GuiGraphicsExtractor parent,
                            final NativeUiViewport viewport, final int mouseX, final int mouseY) {
        super(client, state, mouseX, mouseY);
        this.viewport = viewport;
        this.parent = parent;
        this.pose().scale(viewport.renderScale(), viewport.renderScale());
    }

    // Super's constructor creates the initial scissor in the render state's Java coordinates.
    @Override public int guiWidth() { return this.viewport == null ? super.guiWidth() : this.viewport.width(); }
    @Override public int guiHeight() { return this.viewport == null ? super.guiHeight() : this.viewport.height(); }
    @Override public void requestCursor(final CursorType cursor) { this.parent.requestCursor(cursor); }

    NativeUiViewport viewport() { return this.viewport; }

    @Override
    public void enableScissor(final int left, final int top, final int right, final int bottom) {
        NativeUiScissor.enable(this, new NativeUiLayout.Rect(left, top, right - left, bottom - top));
    }

    @Override
    public boolean containsPointInScissor(final int x, final int y) {
        final var clip = NativeUiScissor.from(this.scissorStack.peek());
        if (clip != null) return clip.pixels().containsPoint(x * this.viewport.scale(), y * this.viewport.scale());
        return super.containsPointInScissor(this.viewport.pixel(x), this.viewport.pixel(y));
    }

    @Override
    public void entity(final EntityRenderState state, final float scale, final Vector3fc translation,
                       final Quaternionfc rotation, final Quaternionfc cameraRotation,
                       final int left, final int top, final int right, final int bottom) {
        // Picture-in-picture extraction does not apply the 2D pose, unlike images, items and text.
        super.entity(state, scale * this.viewport.renderScale(), translation, rotation, cameraRotation,
            this.viewport.pixel(left), this.viewport.pixel(top), this.viewport.pixel(right), this.viewport.pixel(bottom));
    }

    @Override
    public void book(final BookModel model, final Identifier texture, final float scale, final float open, final float flip,
                     final int left, final int top, final int right, final int bottom) {
        // The enchanting book is a picture-in-picture model too, so it needs the same conversion. Java's book renderer
        // pins the model 17 GUI units below the box top, but native enchanting_book_renderer centers it in its control.
        final int height = this.viewport.pixel(bottom) - this.viewport.pixel(top);
        final int pivot = Math.round((top + bottom) / 2F * this.viewport.renderScale()) - JAVA_BOOK_PIVOT;
        super.book(model, texture, scale * this.viewport.renderScale(), open, flip,
            this.viewport.pixel(left), pivot, this.viewport.pixel(right), pivot + height);
    }
}
