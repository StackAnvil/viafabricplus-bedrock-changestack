/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.util.GsonHelper;
import net.raphimc.viabedrock.protocol.rewriter.resourcepack.CustomBlockModel;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Reads explicitly annotated native vertices without changing ordinary Java model validation. */
public final class BedrockBlockModelBounds {

    private BedrockBlockModelBounds() {
    }

    public static @Nullable Vector3f position(final JsonObject element, final String key) {
        if (!GsonHelper.getAsBoolean(element, CustomBlockModel.EXTENDED_BOUNDS, false)) {
            return null;
        }
        final var coordinates = GsonHelper.getAsJsonArray(element, key);
        if (coordinates.size() != 3) {
            throw new JsonParseException("Expected three custom block coordinates");
        }
        final float[] values = new float[3];
        for (int axis = 0; axis < values.length; axis++) {
            values[axis] = GsonHelper.convertToFloat(coordinates.get(axis), key);
            if (!Float.isFinite(values[axis]) || Math.abs(values[axis]) > CustomBlockModel.MAX_COORDINATE) {
                throw new JsonParseException("Custom block geometry exceeds supported bounds");
            }
        }
        return new Vector3f(values);
    }
}
