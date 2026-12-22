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

import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.Objects;
import net.pistonmaster.cubeconverter.model.element.Cube;
import net.pistonmaster.cubeconverter.model.impl.bedrock.BedrockGeometryModel;
import net.pistonmaster.cubeconverter.util.element.Direction;
import net.pistonmaster.cubeconverter.util.element.Vec3;
import net.pistonmaster.cubeconverter.util.element.UVMap;

final class BedrockSkinImages {
    private BedrockSkinImages() { }

    /** Projects authored head faces onto the atlas sampled by Java glyphs and skulls. */
    static BufferedImage javaHeadTexture(final BufferedImage source, final BedrockGeometryModel model) {
        if (model == null || !Float.isFinite(model.textureSize().getX()) || !Float.isFinite(model.textureSize().getY())
            || model.textureSize().getX() <= 0 || model.textureSize().getY() <= 0)
            return javaHeadTexture(source);
        final List<Cube> head = cubes(model, "head");
        final Cube face = head.stream().filter(cube -> cube.getInflate() <= 0).findFirst().orElse(null);
        final Cube hat = cubes(model, "hat").stream().findFirst()
            .orElseGet(() -> head.stream().filter(cube -> cube.getInflate() > 0).findFirst().orElse(null));
        if (!ordinaryHead(face) || hat != null && !ordinaryHead(hat)) return javaHeadTexture(source);
        final int size = Math.max(64, source.getWidth());
        if (sameCoordinates(source, model, face, 0, size) && hat != null && sameCoordinates(source, model, hat, 32, size))
            return javaHeadTexture(source);
        final BufferedImage atlas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        copyFaces(source, atlas, model, face, 0);
        if (hat != null) copyFaces(source, atlas, model, hat, 32);
        return atlas;
    }

    private static List<Cube> cubes(final BedrockGeometryModel model, final String bone) {
        return model.bones().stream().filter(parent -> parent.getName().equalsIgnoreCase(bone))
            .flatMap(parent -> parent.getCubes().entrySet().stream().sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue))
            .toList();
    }

    private static boolean ordinaryHead(final Cube cube) {
        return cube != null && cube.getSize().getX() == 8 && cube.getSize().getY() == 8 && cube.getSize().getZ() == 8
            && cube.getRotation().getX() == 0 && cube.getRotation().getY() == 0 && cube.getRotation().getZ() == 0
            && cube.getUvMap().getUvRotation().values().stream()
                .allMatch(rotation -> rotation == 0 || rotation == 90 || rotation == 180 || rotation == 270);
    }

    private static UVMap target(final int offset) {
        return UVMap.fromBoxUV(new Vec3(8, 8, 8), new Float[]{(float) offset, 0F}, false);
    }

    private static boolean sameCoordinates(final BufferedImage source, final BedrockGeometryModel model,
                                           final Cube cube, final int offset, final int size) {
        if (cube.getUvMap().getUvType() != UVMap.UVType.BOX) return false;
        if (cube.getUvMap().getUvRotation().values().stream().anyMatch(rotation -> rotation != 0)) return false;
        for (final var entry : target(offset).getUvMap().entrySet()) {
            final Float[] uv = cube.getUvMap().getUvMap().get(entry.getKey());
            if (uv == null) return false;
            for (int i = 0; i < 4; i++) {
                final float pixels = uv[i] * (i % 2 == 0 ? source.getWidth() / model.textureSize().getX()
                    : source.getHeight() / model.textureSize().getY());
                if (pixels != entry.getValue()[i] * size / 64) return false;
            }
        }
        return true;
    }

    private static void copyFaces(final BufferedImage source, final BufferedImage atlas, final BedrockGeometryModel model,
                                  final Cube cube, final int offset) {
        final float scale = atlas.getWidth() / 64F;
        for (final var entry : target(offset).getUvMap().entrySet()) {
            final Float[] uv = cube.getUvMap().getUvMap().get(entry.getKey());
            if (uv == null || Arrays.stream(uv).anyMatch(value -> value == null || !Float.isFinite(value))) continue;
            final Float[] destination = entry.getValue();
            final int left = Math.round(Math.min(destination[0], destination[2]) * scale);
            final int top = Math.round(Math.min(destination[1], destination[3]) * scale);
            final int right = Math.round(Math.max(destination[0], destination[2]) * scale);
            final int bottom = Math.round(Math.max(destination[1], destination[3]) * scale);
            final boolean turn = cube.getUvMap().getUvType() != UVMap.UVType.BOX
                && (entry.getKey() == Direction.UP || entry.getKey() == Direction.DOWN);
            final int turns = (int) (cube.getUvMap().getUvRotation().getOrDefault(entry.getKey(), 0F) / 90);
            for (int y = top; y < bottom; y++) for (int x = left; x < right; x++) {
                float u = ((x + .5F) / scale - destination[0]) / (destination[2] - destination[0]);
                float v = ((y + .5F) / scale - destination[1]) / (destination[3] - destination[1]);
                if (turn) { u = 1 - u; v = 1 - v; }
                for (int i = 0; i < turns; i++) {
                    final float previousU = u;
                    u = v;
                    v = 1 - previousU;
                }
                final int sourceX = (int) Math.floor((uv[0] + u * (uv[2] - uv[0])) * source.getWidth() / model.textureSize().getX());
                final int sourceY = (int) Math.floor((uv[1] + v * (uv[3] - uv[1])) * source.getHeight() / model.textureSize().getY());
                if (sourceX >= 0 && sourceY >= 0 && sourceX < source.getWidth() && sourceY < source.getHeight())
                    atlas.setRGB(x, y, source.getRGB(sourceX, sourceY));
            }
        }
    }

    /** Legacy skins keep their head and hat in the top half of the modern square atlas. */
    static BufferedImage javaHeadTexture(final BufferedImage source) {
        final int width = source.getWidth();
        final int height = source.getHeight();
        if (width != height * 2) return source;
        final BufferedImage square = new BufferedImage(width, width, BufferedImage.TYPE_INT_ARGB);
        square.setRGB(0, 0, width, height, source.getRGB(0, 0, width, height, null, 0, width), 0, width);
        return square;
    }

    /** Converts pixels to NativeImage ABGR order with one bulk sRGB read, the same values as per-pixel getRGB. */
    static int[] abgrPixels(final BufferedImage image) {
        final int width = image.getWidth();
        final int[] pixels = readPixels(image, 0, image.getHeight(), null);
        for (int index = 0; index < pixels.length; index++) {
            final int argb = pixels[index];
            pixels[index] = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >>> 16) & 0xFF);
        }
        return pixels;
    }

    /**
     * Whether two skin transports carry the same appearance. Images compare by their sRGB pixels, since every
     * received transport decodes new image objects; every other record component compares by value.
     */
    static boolean sameSkin(final Object first, final Object second) {
        if (first == second) return true;
        if (first == null || second == null || first.getClass() != second.getClass()) return false;
        if (first instanceof BufferedImage image) return samePixels(image, (BufferedImage) second);
        if (first instanceof List<?> list) {
            final List<?> other = (List<?>) second;
            if (list.size() != other.size()) return false;
            for (int index = 0; index < list.size(); index++) if (!sameSkin(list.get(index), other.get(index))) return false;
            return true;
        }
        if (first instanceof Record) {
            for (final RecordComponent component : first.getClass().getRecordComponents()) {
                try {
                    if (!sameSkin(component.getAccessor().invoke(first), component.getAccessor().invoke(second))) return false;
                } catch (final IllegalAccessException | InvocationTargetException e) {
                    return false;
                }
            }
            return true;
        }
        return Objects.equals(first, second);
    }

    private static int[] readPixels(final BufferedImage image, final int y, final int height, final int[] target) {
        // Bedrock decodes straight ARGB. Raster reads also respect subimage offsets and scanline strides.
        if (image.getType() == BufferedImage.TYPE_INT_ARGB)
            return (int[]) image.getRaster().getDataElements(0, y, image.getWidth(), height, target);
        return image.getRGB(0, y, image.getWidth(), height, target, 0, image.getWidth());
    }

    private static boolean samePixels(final BufferedImage first, final BufferedImage second) {
        if (first.getWidth() != second.getWidth() || first.getHeight() != second.getHeight()) return false;
        final int width = first.getWidth();
        final int[] firstRow = new int[width], secondRow = new int[width];
        for (int y = 0; y < first.getHeight(); y++) {
            readPixels(first, y, 1, firstRow);
            readPixels(second, y, 1, secondRow);
            if (!Arrays.equals(firstRow, secondRow)) return false;
        }
        return true;
    }
}
