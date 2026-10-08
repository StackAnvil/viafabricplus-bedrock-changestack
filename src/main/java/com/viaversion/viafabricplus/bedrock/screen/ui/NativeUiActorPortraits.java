/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonElement;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import com.viaversion.viafabricplus.bedrock.render.BedrockGuiActorContext;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/** Native UID selection and camera for admitted real player portraits. */
public final class NativeUiActorPortraits {
    public static final String RENDERER = "live_horse_renderer";
    private final Map<String, BedrockGuiActorContext> contexts = new HashMap<>();
    private final Map<NativeUiScene.Node, String> paths = new java.util.IdentityHashMap<>();
    private Object level;

    public void clear() {
        this.contexts.values().forEach(BedrockGuiActorContext::close);
        this.contexts.clear();
        this.paths.clear();
        this.level = null;
    }

    public void prepare(final NativeUiScene.Node root) {
        this.paths.clear();
        this.path(root, "");
        final var retained = new java.util.HashSet<>(this.paths.values());
        this.contexts.entrySet().removeIf(entry -> {
            if (retained.contains(entry.getKey())) return false;
            entry.getValue().close();
            return true;
        });
    }

    private void path(final NativeUiScene.Node node, final String parent) {
        final String path = parent + "/" + node.name();
        this.paths.put(node, path);
        final Map<String, Integer> occurrences = new HashMap<>();
        for (final var child : node.children()) {
            final int occurrence = occurrences.merge(child.name(), 1, Integer::sum);
            this.path(child, path + "/" + occurrence);
        }
    }

    public static long uniqueId(final NativeUiScene.Node node) {
        final var bag = node.properties().getAsJsonObject("property_bag");
        final JsonElement value = bag == null ? null : bag.get("#entity_id");
        if (value == null) return -1;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Native portrait actor ID must be a string");
        final String text = value.getAsString();
        int start = 0;
        while (start < text.length() && " \t\n\r\f\u000b".indexOf(text.charAt(start)) >= 0) start++;
        int end = start;
        if (end < text.length() && (text.charAt(end) == '+' || text.charAt(end) == '-')) end++;
        final int digits = end;
        while (end < text.length() && text.charAt(end) >= '0' && text.charAt(end) <= '9') end++;
        if (end == digits) throw new IllegalArgumentException("Invalid native portrait actor ID");
        return Long.parseLong(text.substring(start, end));
    }

    public static Camera camera(final NativeUiLayout.Rect rect, final int mode, final float mouseX, final float mouseY) {
        final float dx = mode == 1 ? (mouseX - rect.x() - rect.width() / 2F) / 40F : 3F;
        final float dy = mode == 1 ? (mouseY - rect.y() - rect.height() / 2F) / 40F : 1F;
        return new Camera((float) Math.atan(dy) * 20F, (float) -Math.atan(dx) * 20F, rect.width());
    }

    /** Converts Java's feet origin to the portrait's center before its pitch rotation. */
    public static Vector3f centeredTranslation(final Quaternionfc rotation, final float actorHeight) {
        if (!(actorHeight > 0) || !Float.isFinite(actorHeight))
            throw new IllegalArgumentException("Invalid native portrait actor height");
        return rotation.transform(new Vector3f(0, -actorHeight / 2F, 0)).add(0, 0, -5);
    }

    public void draw(final GuiGraphicsExtractor graphics, final NativeUiLayout.Box box,
                     final float mouseX, final float mouseY, final float partialTick) {
        final Minecraft client = Minecraft.getInstance();
        if (client.level != this.level) {
            this.contexts.values().forEach(BedrockGuiActorContext::close);
            this.contexts.clear();
            this.level = client.level;
        }
        if (!BedrockActorState.supportsUniqueIds()) throw new IllegalArgumentException("Native portrait identity capability is unavailable");
        final String key = this.paths.get(box.node());
        if (key == null) throw new IllegalStateException("Native portrait scene was not prepared");
        final long uniqueId = uniqueId(box.node());
        final var uuid = BedrockActorState.uuidByUniqueId(uniqueId);
        if (uuid == null || client.level == null) {
            this.retire(key);
            return;
        }
        final var entity = client.level.getEntity(uuid);
        if (entity == null || entity.isRemoved()) {
            this.retire(key);
            return;
        }
        if (!(entity instanceof Avatar player)) throw new IllegalArgumentException("Native portrait actor class is not verified");
        final var snapshot = BedrockActorState.state(uuid);
        if (snapshot == null || snapshot.uniqueId() == null) throw new IllegalArgumentException("Native portrait identity is unavailable");
        final var camera = camera(box.bounds(), 1, mouseX, mouseY);
        if (camera.scale() <= 0) return;
        var context = this.contexts.get(key);
        if (context == null || !context.owns(uuid, snapshot.lifetime())) {
            if (context != null) context.close();
            context = new BedrockGuiActorContext(uuid, snapshot.lifetime());
            this.contexts.put(key, context);
        }
        context.camera(camera.pitch(), camera.yaw());
        final var renderState = context.scoped(() -> client.getEntityRenderDispatcher().extractEntity(player, partialTick));
        context.requireSupportedEffects();
        if (!(renderState instanceof AvatarRenderState state)) throw new IllegalArgumentException("Invalid native portrait player state");
        final var rotation = new Quaternionf().rotateX((float) Math.toRadians(camera.pitch()));
        graphics.entity(state, camera.scale(), centeredTranslation(rotation, state.boundingBoxHeight),
                rotation, null,
                Math.round(box.bounds().x()), Math.round(box.bounds().y()),
                Math.round(box.bounds().x() + box.bounds().width()), Math.round(box.bounds().y() + box.bounds().height()));
    }

    private void retire(final String key) {
        final var context = this.contexts.remove(key);
        if (context != null) context.close();
    }

    public record Camera(float pitch, float yaw, float scale) {}
}
