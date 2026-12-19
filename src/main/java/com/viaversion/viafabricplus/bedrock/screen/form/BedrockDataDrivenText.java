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

package com.viaversion.viafabricplus.bedrock.screen.form;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.render.oreui.OreUiAssets;
import com.viaversion.viafabricplus.bedrock.render.oreui.OreUiGlyphs;
import com.viaversion.viafabricplus.bedrock.render.oreui.OreUiText;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiViewport;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Form text in the OreUI faces, in native UI units. Body text (Minecraft Seven Pixel Perfect), headers (Minecraft Ten
 * v2) and control text (Minecraft Seven v2) draw from the OreUI bundle through the OreUI glyph pipeline at physical
 * resolution. Without the shaping library they fall back to the Java font, scaled to their size.
 * Other OreUI routes reuse this renderer for their typography types.
 */
public final class BedrockDataDrivenText implements AutoCloseable {
    /** CSS face, font size, line height and letter spacing in GUI pixels (rem × 5). */
    public enum Face {
        HEADER("Minecraft Ten v2", 12F, 12F, 0F),
        BODY("Minecraft Seven Pixel Perfect", 9F, 9F, 0F),
        LABEL("Minecraft Seven v2", 8F, 10F, 0F),
        DESCRIPTION("Minecraft Seven v2", 7F, 10F, 0F),
        INPUT("Minecraft Seven v2", 8F, 14F, 0F),
        /** Typography {@code header3}: 3.2rem on a 4rem line with 0.04rem letter spacing. */
        TYPOGRAPHY_HEADER3("Minecraft Ten v2", 16F, 20F, .2F),
        /** Typography {@code body}, also used by {@code secondaryButton}: 1.6rem on a 2rem line. */
        TYPOGRAPHY_BODY("Minecraft Seven v2", 8F, 10F, .2F),
        /** Typography {@code primaryButton}: 2rem on a 2.4rem line. */
        TYPOGRAPHY_PRIMARY_BUTTON("Minecraft Ten v2", 10F, 12F, .2F);

        final String family;
        public final float size, lineHeight, letterSpacing;

        Face(final String family, final float size, final float lineHeight, final float letterSpacing) {
            this.family = family;
            this.size = size;
            this.lineHeight = lineHeight;
            this.letterSpacing = letterSpacing;
        }
    }

    /** Text with one color per character; 0 keeps the element color. */
    record Formatted(String text, int[] colors) {
        static Formatted plain(final String text) { return new Formatted(text, new int[text.length()]); }

        Formatted sub(final int start, final int end) {
            final int[] slice = new int[end - start];
            System.arraycopy(this.colors, start, slice, 0, slice.length);
            return new Formatted(this.text.substring(start, end), slice);
        }
    }

    private final Font font;
    private final Map<String, OreUiAssets.Face> faces = new HashMap<>();
    // Layout measures every frame; shaping the same strings again would be wasted work.
    private final LinkedHashMap<Key, Float> widths = new LinkedHashMap<>(256, .75F, true);
    private final LinkedHashMap<Key, OreUiText.Prepared> prepared = new LinkedHashMap<>(256, .75F, true);
    private OreUiText oreUi;
    private OreUiGlyphs glyphs;
    private boolean unavailable;

    /** Text drawn in native UI units, rasterized at the native UI scale. */
    public BedrockDataDrivenText(final Font font) {
        this.font = font;
    }

    /**
     * Applies the HBUI {@code §} palette used by OreUI text (qI): colors per code, {@code §l} and {@code §o} removed,
     * {@code §r} resets. This differs from the Java palette.
     */
    static Formatted format(final String raw) {
        final StringBuilder text = new StringBuilder();
        final List<Integer> colors = new ArrayList<>();
        int color = 0;
        for (int index = 0; index < raw.length(); index++) {
            final char c = raw.charAt(index);
            if (c == '§' && index + 1 < raw.length()) {
                final char code = Character.toLowerCase(raw.charAt(++index));
                if (code == 'r') color = 0;
                else {
                    final int mapped = palette(code);
                    if (mapped != 0) color = mapped;
                }
                continue;
            }
            text.append(c);
            colors.add(color);
        }
        return new Formatted(text.toString(), colors.stream().mapToInt(Integer::intValue).toArray());
    }

    private static int palette(final char code) {
        final int rgb = switch (code) {
            case '0' -> 0x000000; case '1' -> 0x5245FF; case '2' -> 0x00AA00; case '3' -> 0x00AAAA;
            case '4' -> 0xD00000; case '5' -> 0xB50BB5; case '6' -> 0xFFAA00; case '7' -> 0xAAAAAA;
            case '8' -> 0x666666; case '9' -> 0x447FFF; case 'a' -> 0x55FF55; case 'b' -> 0x55FFFF;
            case 'c' -> 0xFF5555; case 'd' -> 0xFF55FF; case 'e' -> 0xFFFF55; case 'f' -> 0xFFFFFF;
            case 'g' -> 0xDDD605; case 'h' -> 0xD9CCB8; case 'i' -> 0xAAB4B7; case 'j' -> 0x7C5F6A;
            case 'm' -> 0xE1151F; case 'n' -> 0xC87363; case 'p' -> 0xFFBF1E; case 'q' -> 0x14A045;
            case 's' -> 0x5FECFF; case 't' -> 0x577BFF; case 'u' -> 0xB66CDD; case 'v' -> 0xFF6A00;
            default -> -1;
        };
        return rgb < 0 ? 0 : 0xFF000000 | rgb;
    }

    private record Key(Face face, String text, float scale) {}

    /** Letter-spaced text is measured and drawn one character at a time. */
    private static boolean spaced(final Face face, final String text) {
        return face.letterSpacing != 0 && text.codePointCount(0, text.length()) > 1;
    }

    public float width(final Face face, final String text) {
        if (text.isEmpty()) return 0;
        final Key key = new Key(face, text, guiScale());
        final Float cached = this.widths.get(key);
        if (cached != null) return cached;
        final float width = this.measure(face, text);
        this.widths.put(key, width);
        if (this.widths.size() > 4096) this.widths.pollFirstEntry();
        return width;
    }

    private float measure(final Face face, final String text) {
        if (spaced(face, text)) {
            // Letter spacing follows every character but the last, as in OreUI line construction.
            float width = 0;
            int characters = 0;
            for (int index = 0; index < text.length(); index = text.offsetByCodePoints(index, 1), characters++) {
                width += this.width(face, text.substring(index, text.offsetByCodePoints(index, 1)));
            }
            return width + face.letterSpacing * (characters - 1);
        }
        final var prepared = this.prepare(face, text);
        if (prepared != null) {
            final float scale = guiScale();
            return prepared.run().advanceX() / 64F * (face.size * scale / prepared.shapingPixels()) / scale;
        }
        return this.font.width(text) * face.size / this.font.lineHeight;
    }

    /**
     * Wraps at spaces, then breaks words that are wider than a line. The space at a break is dropped unless it starts a
     * color span. Every paragraph keeps at least one line.
     */
    List<Formatted> wrap(final Face face, final Formatted text, final float width) {
        final List<Formatted> lines = new ArrayList<>();
        final String value = text.text();
        int start = 0;
        while (start <= value.length()) {
            final int newline = value.indexOf('\n', start);
            final int end = newline < 0 ? value.length() : newline;
            this.wrapParagraph(face, text, start, end, width, lines);
            if (newline < 0) break;
            start = newline + 1;
        }
        return lines;
    }

    private void wrapParagraph(final Face face, final Formatted text, final int start, final int end, final float width,
                               final List<Formatted> lines) {
        final String value = text.text();
        int lineStart = start;
        while (true) {
            if (this.width(face, value.substring(lineStart, end)) <= width || lineStart >= end) {
                lines.add(text.sub(lineStart, end));
                return;
            }
            int cut = -1;
            for (int index = end; index > lineStart; index--) {
                if (value.charAt(index - 1) == ' ' && this.width(face, value.substring(lineStart, index - 1)) <= width) {
                    cut = index - 1;
                    break;
                }
            }
            if (cut <= lineStart) {
                // break-word: the longest prefix that fits, at least one character.
                cut = lineStart + 1;
                while (cut < end && this.width(face, value.substring(lineStart, cut + 1)) <= width) cut++;
                lines.add(text.sub(lineStart, cut));
                lineStart = cut;
            } else {
                lines.add(text.sub(lineStart, cut));
                // A space that starts a color span stays at the start of the next line, as native draws " codes.".
                lineStart = cut > start && text.colors()[cut] != text.colors()[cut - 1] ? cut : cut + 1;
            }
        }
    }

    /** Single-line text cut with an ellipsis, as {@code text-overflow: ellipsis}. */
    public String ellipsize(final Face face, final String text, final float width) {
        if (this.width(face, text) <= width) return text;
        for (int end = text.length() - 1; end > 0; end--) {
            final String candidate = text.substring(0, end) + "…";
            if (this.width(face, candidate) <= width) return candidate;
        }
        return "…";
    }

    /** Draws one line whose line box starts at {@code top}. {@code shadow} is an ARGB color or 0 for none. */
    void draw(final GuiGraphicsExtractor graphics, final Face face, final Formatted line, final float x, final float top,
              final int color, final int shadow) {
        float pen = x;
        int index = 0;
        final String text = line.text();
        while (index < text.length()) {
            final int runColor = line.colors()[index];
            int end = index + 1;
            while (end < text.length() && line.colors()[end] == runColor) end++;
            final String run = text.substring(index, end);
            this.drawRun(graphics, face, run, pen, top, runColor == 0 ? color : runColor | color & 0xFF000000, shadow);
            pen += this.width(face, run) + (end < text.length() ? face.letterSpacing : 0);
            index = end;
        }
    }

    public void draw(final GuiGraphicsExtractor graphics, final Face face, final String text, final float x, final float top,
                     final int color, final int shadow) {
        this.drawRun(graphics, face, text, x, top, color, shadow);
    }

    private void drawRun(final GuiGraphicsExtractor graphics, final Face face, final String text, final float x, final float top,
                         final int color, final int shadow) {
        if (text.isEmpty()) return;
        if (spaced(face, text)) {
            float pen = x;
            for (int index = 0; index < text.length(); index = text.offsetByCodePoints(index, 1)) {
                final String character = text.substring(index, text.offsetByCodePoints(index, 1));
                this.drawRun(graphics, face, character, pen, top, color, shadow);
                pen += this.width(face, character) + face.letterSpacing;
            }
            return;
        }
        final var prepared = this.prepare(face, text);
        if (prepared != null) {
            final float scale = guiScale();
            graphics.pose().pushMatrix();
            try {
                graphics.pose().scale(1F / scale, 1F / scale);
                final var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                // The OreUI text shadow is a 0.2rem offset copy.
                if (shadow != 0) this.glyphs.drawLine(graphics, prepared, (x + 1) * scale, (top + 1) * scale, face.size * scale,
                    face.lineHeight * scale, tint(shadow), sampler, false);
                this.glyphs.drawLine(graphics, prepared, x * scale, top * scale, face.size * scale, face.lineHeight * scale,
                    tint(color), sampler, false);
                return;
            } catch (final IOException | RuntimeException failure) {
                this.disable(failure);
            } finally {
                graphics.pose().popMatrix();
            }
        }
        final float factor = face.size / this.font.lineHeight;
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(x, top + (face.lineHeight - face.size) / 2);
            graphics.pose().scale(factor, factor);
            if (shadow != 0) graphics.text(this.font, text, 1, 1, shadow, false);
            graphics.text(this.font, text, 0, 0, color, false);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private OreUiText.Prepared prepare(final Face face, final String text) {
        if (this.unavailable || text.isEmpty()) return null;
        final Key key = new Key(face, text, guiScale());
        final OreUiText.Prepared cached = this.prepared.get(key);
        if (cached != null) return cached;
        final OreUiText.Prepared result = this.shape(face, text);
        if (result != null) {
            this.prepared.put(key, result);
            if (this.prepared.size() > 512) this.prepared.pollFirstEntry();
        }
        return result;
    }

    private OreUiText.Prepared shape(final Face face, final String text) {
        try {
            if (this.oreUi == null) {
                this.oreUi = OreUiText.bundled();
                this.glyphs = new OreUiGlyphs();
            }
            final OreUiAssets.Face resolved = this.faces.computeIfAbsent(face.family, family -> this.oreUi.assets().faces().stream()
                .filter(candidate -> candidate.family().equals(family) && candidate.weight() == 400 && candidate.style().equals("normal"))
                .findFirst().orElse(null));
            if (resolved == null) throw new IOException("Missing the OreUI face " + face.family);
            return this.oreUi.prepareDefault(resolved, Math.max(1, Math.round(face.size * guiScale())), text, "en");
        } catch (final IOException | RuntimeException | LinkageError failure) {
            this.disable(failure);
            return null;
        }
    }

    private void disable(final Throwable failure) {
        if (this.unavailable) return;
        this.unavailable = true;
        this.widths.clear();
        this.prepared.clear();
        ViaFabricPlusBedrock.impl().logger().warn("OreUI form text is unavailable; using the Java font", failure);
        this.close();
    }

    private float guiScale() {
        return NativeUiViewport.current().scale();
    }

    private static OreUiGlyphs.Tint tint(final int argb) {
        return new OreUiGlyphs.Tint((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
    }

    @Override
    public void close() {
        try { if (this.oreUi != null) this.oreUi.close(); }
        catch (final IOException ignored) { }
        if (this.glyphs != null) this.glyphs.close();
        this.oreUi = null;
        this.glyphs = null;
    }
}
