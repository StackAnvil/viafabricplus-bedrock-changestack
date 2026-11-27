/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.internal.LazilyParsedNumber;
import java.math.BigInteger;
import net.raphimc.viabedrock.api.resourcepack.ui.JsonUiProgram;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Bounded resolved UI geometry and opaque controller annotations shared by forms and containers. */
public record NativeUiScene(Node root) {
    private static final Set<String> TYPES = Set.of("screen", "panel", "label", "image", "button", "toggle",
        "stack_panel", "grid", "scroll_view", "scrollbar_box", "scroll_track", "collection_panel", "factory", "custom",
        "slider", "slider_box", "edit_box", "input_panel");

    /** Matches the core scene bound; the accepted 549-slot CubeCraft EggWars shop resolves to 15,296 nodes. */
    static final int MAX_NODES = JsonUiProgram.MAX_SCENE_NODES;

    public static NativeUiScene parse(final String json, final Set<String> renderers) {
        return parse(JsonParser.parseString(json).getAsJsonObject(), renderers);
    }

    /** Reads a scene resolved by ViaBedrock without serializing its shaded Gson tree to text and parsing it again. */
    public static NativeUiScene parse(final com.viaversion.viaversion.libs.gson.JsonObject scene, final Set<String> renderers) {
        return parse(copy(scene, 0).getAsJsonObject(), renderers);
    }

    private static JsonElement copy(final com.viaversion.viaversion.libs.gson.JsonElement value, final int depth) {
        if (depth > 512) throw new IllegalArgumentException("Native UI scene exceeds layout limits");
        if (value.isJsonObject()) {
            final JsonObject object = new JsonObject();
            for (final var entry : value.getAsJsonObject().entrySet()) object.add(entry.getKey(), copy(entry.getValue(), depth + 1));
            return object;
        }
        if (value.isJsonArray()) {
            final JsonArray array = new JsonArray();
            for (final var element : value.getAsJsonArray()) array.add(copy(element, depth + 1));
            return array;
        }
        if (value.isJsonNull()) return JsonNull.INSTANCE;
        final var primitive = value.getAsJsonPrimitive();
        if (primitive.isBoolean()) return new JsonPrimitive(primitive.getAsBoolean());
        if (primitive.isString()) return new JsonPrimitive(primitive.getAsString());
        // Text keeps the exact decimal digits, as the serialized round trip did.
        return new JsonPrimitive(new LazilyParsedNumber(primitive.getAsString()));
    }

    private static NativeUiScene parse(final JsonObject scene, final Set<String> renderers) {
        final int format = scene.get("format").getAsBigDecimal().intValueExact();
        if (format != 1 && format != 2) throw new IllegalArgumentException("Unsupported native UI format");
        return new NativeUiScene(node(scene.getAsJsonObject("root"), 0, new int[1], true, renderers));
    }

    public static void validateVisibleControls(final Node node, final Set<String> renderers) {
        validateVisibleControls(node, true, renderers);
    }

    private static void validateVisibleControls(final Node node, final boolean inheritedVisible, final Set<String> renderers) {
        final boolean visible = inheritedVisible && node.flag("visible", true) && !node.flag("ignored", false);
        if (visible && (!TYPES.contains(node.type()) || node.type().equals("custom") && !renderers.contains(node.string("renderer", ""))))
            throw new IllegalArgumentException("Unsupported native UI control: " + node.type());
        for (final var child : node.children()) validateVisibleControls(child, visible, renderers);
    }

    private static Node node(final JsonObject value, final int depth, final int[] count, final boolean inheritedVisible,
                             final Set<String> renderers) {
        if (depth > 64 || ++count[0] > MAX_NODES) throw new IllegalArgumentException("Native UI scene exceeds layout limits");
        final String type = string(value, "type", "panel");
        final boolean visible = inheritedVisible && flag(value, "visible", true) && !flag(value, "ignored", false);
        if (visible && (!TYPES.contains(type) || type.equals("custom") && !renderers.contains(string(value, "renderer", ""))))
            throw new IllegalArgumentException("Unsupported native UI control: " + type);
        final List<Node> children = new ArrayList<>();
        if (value.has("children")) for (final JsonElement child : value.getAsJsonArray("children"))
            children.add(node(child.getAsJsonObject(), depth + 1, count, visible, renderers));
        // The JSON parser created this tree exclusively for this scene. Transfer its properties
        // after constructing the children rather than duplicating every nested property.
        final JsonObject properties = value;
        properties.remove("children");
        final int action = value.has("action") ? value.get("action").getAsBigDecimal().intValueExact() : Integer.MIN_VALUE;
        return new Node(string(value, "name", ""), type, properties, List.copyOf(children), action);
    }

    public static String string(final JsonObject properties, final String key, final String fallback) {
        final JsonElement value = properties.get(key);
        return value == null || !value.isJsonPrimitive() ? fallback : value.getAsString();
    }

    static boolean flag(final JsonObject properties, final String key, final boolean fallback) {
        final JsonElement value = properties.get(key);
        if (value == null || !value.isJsonPrimitive()) return fallback;
        final var primitive = value.getAsJsonPrimitive();
        if (primitive.isBoolean()) return primitive.getAsBoolean();
        if (!primitive.isNumber()) return fallback;
        // Native component readers accept JsonCpp signed/unsigned integers, but not real values.
        final String encoded = primitive.getAsString();
        if (encoded.indexOf('.') >= 0 || encoded.indexOf('e') >= 0 || encoded.indexOf('E') >= 0) return fallback;
        try {
            final BigInteger integer = new BigInteger(encoded);
            if (integer.bitLength() > (integer.signum() < 0 ? 63 : 64)) return fallback;
            return integer.signum() != 0;
        } catch (final NumberFormatException invalid) {
            return fallback;
        }
    }

    public record Node(String name, String type, JsonObject properties, List<Node> children, int action) {
        public String string(final String key, final String fallback) {
            return NativeUiScene.string(this.properties, key, fallback);
        }

        public float number(final String key, final float fallback) {
            final JsonElement value = this.properties.get(key);
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return fallback;
            final float result = value.getAsFloat();
            if (!Float.isFinite(result)) throw new IllegalArgumentException("Non-finite native UI property");
            return result;
        }

        public boolean flag(final String key, final boolean fallback) {
            return NativeUiScene.flag(this.properties, key, fallback);
        }

        public boolean interactive() {
            return this.type.equals("toggle") || this.action != Integer.MIN_VALUE || this.properties.has("input") || this.properties.has("command")
                || this.properties.has("recipe_actions") || this.properties.has("inventory_actions") || this.properties.has("inventory_command") || this.properties.has("url");
        }

        public boolean scroll() {
            return this.type.equals("scroll_view");
        }
    }

}
