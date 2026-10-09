/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.awt.image.BufferedImage;

final class BedrockSkinImages {
    private BedrockSkinImages() { }

    /** Legacy skins keep their head and hat in the top half of the modern square atlas. */
    static BufferedImage javaHeadTexture(final BufferedImage source) {
        final int width = source.getWidth();
        final int height = source.getHeight();
        if (width != height * 2) return source;
        final BufferedImage square = new BufferedImage(width, width, BufferedImage.TYPE_INT_ARGB);
        square.setRGB(0, 0, width, height, source.getRGB(0, 0, width, height, null, 0, width), 0, width);
        return square;
    }
}
