/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.oreui;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.w3c.dom.Node;

/** Bounded original GIF frames retain their palette, transparency, disposal and delivery durations. */
public final class OreUiAnimation {
    private static final long MAX_DECODED_BYTES = 16 * 1024 * 1024;
    private final int width, height;
    private final List<Frame> frames;
    private final long duration;

    private OreUiAnimation(final int width, final int height, final List<Frame> frames, final long duration) {
        this.width = width; this.height = height; this.frames = List.copyOf(frames); this.duration = duration;
    }

    public static OreUiAnimation decode(final byte[] bytes) throws IOException {
        if (bytes.length < 13 || bytes.length > 16 * 1024 * 1024) throw new IOException("Invalid OreUI animation size");
        final var readers = ImageIO.getImageReadersByFormatName("gif");
        if (!readers.hasNext()) throw new IOException("GIF decoder is unavailable");
        final var reader = readers.next();
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            reader.setInput(input, false, false);
            final Node screen = child(reader.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0"), "LogicalScreenDescriptor");
            final int width = integer(screen, "logicalScreenWidth"), height = integer(screen, "logicalScreenHeight");
            final int count = reader.getNumImages(true);
            if (width <= 0 || height <= 0 || width > 2048 || height > 2048 || count < 1 || count > 256
                    || (long) width * height * 4 * count > MAX_DECODED_BYTES) throw new IOException("OreUI animation exceeds decoded limits");
            int[] canvas = new int[width * height];
            final List<Frame> frames = new ArrayList<>();
            long duration = 0;
            for (int index = 0; index < count; index++) {
                final Node metadata = reader.getImageMetadata(index).getAsTree("javax_imageio_gif_image_1.0");
                final Node image = child(metadata, "ImageDescriptor"), control = child(metadata, "GraphicControlExtension");
                final int left = integer(image, "imageLeftPosition"), top = integer(image, "imageTopPosition");
                final int frameWidth = integer(image, "imageWidth"), frameHeight = integer(image, "imageHeight");
                final int delay = integer(control, "delayTime") * 10;
                if (left < 0 || top < 0 || frameWidth <= 0 || frameHeight <= 0 || left + frameWidth > width
                        || top + frameHeight > height || delay <= 0) throw new IOException("Unsupported OreUI animation frame");
                final String disposal = attribute(control, "disposalMethod");
                final int[] previous = disposal.equals("restoreToPrevious") ? canvas.clone() : null;
                final var decoded = reader.read(index);
                if (decoded.getWidth() != frameWidth || decoded.getHeight() != frameHeight) throw new IOException("Invalid OreUI GIF frame dimensions");
                for (int y = 0; y < frameHeight; y++) for (int x = 0; x < frameWidth; x++) {
                    final int argb = decoded.getRGB(x, y);
                    if ((argb >>> 24) != 0) canvas[(top + y) * width + left + x] = argb;
                }
                frames.add(new Frame(canvas.clone(), delay)); duration += delay;
                switch (disposal) {
                    case "restoreToBackgroundColor" -> {
                        // Acquired OreUI GIFs use a transparent background; opaque backgrounds are unsupported.
                        if (!attribute(control, "transparentColorFlag").equals("TRUE")) throw new IOException("Opaque GIF background disposal is unsupported");
                        for (int y = top; y < top + frameHeight; y++) Arrays.fill(canvas, y * width + left, y * width + left + frameWidth, 0);
                    }
                    case "restoreToPrevious" -> canvas = previous;
                    case "none", "doNotDispose" -> { }
                    default -> throw new IOException("Unsupported OreUI GIF disposal");
                }
            }
            return new OreUiAnimation(width, height, frames, duration);
        } catch (final RuntimeException failure) { throw new IOException("Invalid OreUI animation", failure); }
        finally { reader.dispose(); }
    }

    public int width() { return this.width; }
    public int height() { return this.height; }
    public List<Frame> frames() { return this.frames; }
    public long durationMillis() { return this.duration; }
    public Frame frame(final long elapsedMillis) {
        long time = Math.floorMod(elapsedMillis, this.duration);
        for (final var frame : this.frames) { if (time < frame.durationMillis) return frame; time -= frame.durationMillis; }
        throw new AssertionError("Animation duration does not cover its frames");
    }
    public static final class Frame {
        private final int[] argb;
        private final int durationMillis;
        private Frame(final int[] argb, final int durationMillis) { this.argb = argb; this.durationMillis = durationMillis; }
        public int[] argb() { return this.argb.clone(); }
        public int durationMillis() { return this.durationMillis; }
    }
    private static Node child(final Node parent, final String name) throws IOException {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) if (node.getNodeName().equals(name)) return node;
        throw new IOException("Missing GIF metadata: " + name);
    }
    private static String attribute(final Node node, final String name) throws IOException {
        final Node attribute = node.getAttributes().getNamedItem(name);
        if (attribute == null) throw new IOException("Missing GIF attribute: " + name);
        return attribute.getNodeValue();
    }
    private static int integer(final Node node, final String name) throws IOException { return Integer.parseInt(attribute(node, name)); }
}
