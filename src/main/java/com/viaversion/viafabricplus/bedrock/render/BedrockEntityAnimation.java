/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viaversion.libs.gson.JsonElement;
import com.viaversion.viaversion.libs.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.raphimc.viabedrock.api.util.MoLangEngine;
import team.unnamed.mocha.MochaEngine;
import team.unnamed.mocha.parser.ast.AccessExpression;
import team.unnamed.mocha.parser.ast.BinaryExpression;
import team.unnamed.mocha.parser.ast.CallExpression;
import team.unnamed.mocha.parser.ast.DoubleExpression;
import team.unnamed.mocha.parser.ast.Expression;
import team.unnamed.mocha.parser.ast.IdentifierExpression;
import team.unnamed.mocha.parser.ast.TernaryConditionalExpression;
import team.unnamed.mocha.parser.ast.UnaryExpression;
import team.unnamed.mocha.runtime.Scope;
import team.unnamed.mocha.runtime.value.MutableObjectBinding;
import team.unnamed.mocha.runtime.value.ObjectValue;
import team.unnamed.mocha.runtime.value.Value;
import java.io.IOException;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.cube.converter.data.bedrock.BedrockEntityData;

/** Looping bone channels with numeric keyframes and verified camera and timing MoLang queries. */
record BedrockEntityAnimation(float length, Map<String, Bone> bones) {

    private static final Scope BASE_SCOPE = MochaEngine.createStandard().scope();
    private static final Set<String> QUERIES = Set.of("rotation_to_camera", "body_y_rotation", "life_time", "anim_time");
    private static final float DEGREES_TO_RADIANS = (float) (Math.PI / 180D);

    static Map<String, BedrockEntityAnimation> load(final ResourcePackStorage packs) {
        final Map<String, BedrockEntityAnimation> animations = new HashMap<>();
        for (var pack : packs.getPackStackBottomToTop()) {
            for (String path : pack.content().getFilesDeep("animations/", ".json")) {
                try {
                    final JsonObject definitions = pack.content().getJson(path).getAsJsonObject("animations");
                    if (definitions == null) {
                        continue;
                    }
                    for (var entry : definitions.entrySet()) {
                        final BedrockEntityAnimation animation = parse(entry.getValue().getAsJsonObject());
                        if (animation == null) {
                            animations.remove(entry.getKey());
                        } else {
                            animations.put(entry.getKey(), animation);
                        }
                    }
                } catch (RuntimeException ignored) {
                    // An invalid file must not prevent other packs from providing animations.
                }
            }
        }
        return Map.copyOf(animations);
    }

    static List<BedrockEntityAnimation> select(final Map<String, BedrockEntityAnimation> library, final BedrockEntityData entity) {
        final List<BedrockEntityAnimation> selected = new ArrayList<>();
        for (var animate : entity.getScripts().animates()) {
            if (!animate.expression().isBlank()) {
                continue;
            }
            final String identifier = entity.getAnimations().get(animate.name());
            if (identifier == null) {
                continue;
            }
            final BedrockEntityAnimation animation = library.get(identifier);
            if (animation != null) {
                selected.add(animation);
            }
        }
        return List.copyOf(selected);
    }

    static BedrockEntityAnimation parse(final JsonObject json) {
        if (!json.has("loop") || !json.get("loop").getAsBoolean()
            || json.has("anim_time_update") || json.has("blend_weight") || json.has("override_previous_animation")
            || json.has("start_delay") || json.has("loop_delay")) {
            return null;
        }
        final JsonObject boneData = json.getAsJsonObject("bones");
        if (boneData == null) {
            return null;
        }
        final Map<String, Bone> bones = new HashMap<>();
        float lastFrame = 0F;
        for (var entry : boneData.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                return null;
            }
            final JsonObject channels = entry.getValue().getAsJsonObject();
            for (String channel : channels.keySet()) {
                if (!channel.equals("position") && !channel.equals("rotation")) {
                    return null;
                }
            }
            final Channel position = channels.has("position") ? Channel.parse(channels.get("position")) : null;
            final Channel rotation = channels.has("rotation") ? Channel.parse(channels.get("rotation")) : null;
            if (position != null || rotation != null) {
                bones.put(entry.getKey(), new Bone(position, rotation));
                lastFrame = Math.max(lastFrame, Math.max(position == null ? 0F : position.lastFrame(), rotation == null ? 0F : rotation.lastFrame()));
            }
        }
        if (bones.isEmpty()) {
            return null;
        }
        final float length = json.has("animation_length") ? json.get("animation_length").getAsFloat() : lastFrame > 0F ? lastFrame : 1F;
        if (!Float.isFinite(length) || length <= 0F || length < lastFrame) {
            return null;
        }
        return new BedrockEntityAnimation(length, Map.copyOf(bones));
    }

    void apply(final ModelPart root, final Frame frame) {
        final float time = frame.seconds % this.length;
        final Scope scope = BASE_SCOPE.copy();
        final MutableObjectBinding queries = new MutableObjectBinding();
        queries.set("body_y_rotation", Value.of(frame.bodyYaw));
        queries.set("life_time", Value.of(frame.seconds));
        queries.set("anim_time", Value.of(time));
        queries.set("rotation_to_camera", (team.unnamed.mocha.runtime.value.Function<Object>) (_, arguments) ->
            Value.of(arguments.length() == 1 ? frame.rotationToCamera((int) arguments.next().eval().getAsNumber()) : 0F));
        queries.block();
        scope.set("query", queries);
        scope.set("q", queries);
        final Function<String, ModelPart> lookup = root.createPartLookup();
        for (var entry : this.bones.entrySet()) {
            final ModelPart part = lookup.apply(entry.getKey());
            if (part == null) {
                continue;
            }
            final Bone bone = entry.getValue();
            if (bone.position != null) {
                final Vec3 position = bone.position.sample(time, scope);
                part.x += position.x;
                part.y -= position.y;
                part.z += position.z;
            }
            if (bone.rotation != null) {
                final Vec3 rotation = bone.rotation.sample(time, scope);
                part.xRot += rotation.x * DEGREES_TO_RADIANS;
                part.yRot += rotation.y * DEGREES_TO_RADIANS;
                part.zRot += rotation.z * DEGREES_TO_RADIANS;
            }
        }
    }

    private record Bone(Channel position, Channel rotation) {
    }

    private record Vec3(float x, float y, float z) {

        private Vec3 interpolate(final Vec3 next, final float fraction) {
            return new Vec3(
                this.x + (next.x - this.x) * fraction,
                this.y + (next.y - this.y) * fraction,
                this.z + (next.z - this.z) * fraction
            );
        }

    }

    record Frame(float seconds, float bodyYaw, double cameraOffsetX, double cameraOffsetY, double cameraOffsetZ) {

        float rotationToCamera(final int axis) {
            if (axis < 0 || axis > 1) {
                return 0F;
            }
            // Target 1.26.51.1 query callback 14065a850 normalizes camera minus actor.
            final double length = Math.sqrt(this.cameraOffsetX * this.cameraOffsetX
                + this.cameraOffsetY * this.cameraOffsetY + this.cameraOffsetZ * this.cameraOffsetZ);
            final double x = length < 0.0001D ? 0D : this.cameraOffsetX / length;
            final double y = length < 0.0001D ? 0D : this.cameraOffsetY / length;
            final double z = length < 0.0001D ? 0D : this.cameraOffsetZ / length;
            return axis == 1 ? (float) Math.toDegrees(Math.atan2(z, x)) - 90F
                : (float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));
        }

    }

    private record Component(float constant, List<Expression> expression) {

        private static Component parse(final JsonElement value) {
            if (!value.isJsonPrimitive()) {
                return null;
            }
            if (value.getAsJsonPrimitive().isNumber()) {
                final float number = value.getAsFloat();
                return Float.isFinite(number) ? new Component(number, List.of()) : null;
            }
            if (!value.getAsJsonPrimitive().isString()) {
                return null;
            }
            try {
                final List<Expression> expressions = MoLangEngine.parse(value.getAsString());
                return expressions.size() == 1 && supported(expressions.getFirst())
                    ? new Component(0F, expressions) : null;
            } catch (IOException invalid) {
                return null;
            }
        }

        private static boolean supported(final Expression expression) {
            if (expression instanceof DoubleExpression) {
                return true;
            }
            if (expression instanceof AccessExpression access && access.object() instanceof IdentifierExpression identifier) {
                return switch (identifier.name()) {
                    case "query", "q" -> QUERIES.contains(access.property());
                    case "math" -> ((ObjectValue) BASE_SCOPE.get("math")).get(access.property()) != null;
                    default -> false;
                };
            }
            if (expression instanceof CallExpression call) {
                return supported(call.function()) && call.arguments().stream().allMatch(Component::supported);
            }
            if (expression instanceof UnaryExpression unary) {
                return supported(unary.expression());
            }
            if (expression instanceof BinaryExpression binary) {
                return binary.op() != BinaryExpression.Op.ASSIGN && binary.op() != BinaryExpression.Op.ARROW
                    && supported(binary.left()) && supported(binary.right());
            }
            if (expression instanceof TernaryConditionalExpression ternary) {
                return supported(ternary.condition()) && supported(ternary.trueExpression()) && supported(ternary.falseExpression());
            }
            return false;
        }

        private float evaluate(final Scope scope) {
            final float result = this.expression.isEmpty() ? this.constant : (float) MoLangEngine.eval(scope, this.expression).getAsNumber();
            return Float.isFinite(result) ? result : 0F;
        }

    }

    private record Vector(Component x, Component y, Component z) {

        private static Vector parse(final JsonElement value) {
            if (!value.isJsonArray()) {
                final Component component = Component.parse(value);
                return component == null ? null : new Vector(component, component, component);
            }
            final var array = value.getAsJsonArray();
            if (array.size() != 1 && array.size() != 3) {
                return null;
            }
            final Component x = Component.parse(array.get(0));
            final Component y = Component.parse(array.get(array.size() == 1 ? 0 : 1));
            final Component z = Component.parse(array.get(array.size() == 1 ? 0 : 2));
            return x == null || y == null || z == null ? null : new Vector(x, y, z);
        }

        private Vec3 evaluate(final Scope scope) {
            return new Vec3(this.x.evaluate(scope), this.y.evaluate(scope), this.z.evaluate(scope));
        }

    }

    private record Keyframe(float time, Vector value) {
    }

    private record Channel(List<Keyframe> keyframes) {

        private static Channel parse(final JsonElement value) {
            if (!value.isJsonObject()) {
                final Vector vector = Vector.parse(value);
                return vector == null ? null : new Channel(List.of(new Keyframe(0F, vector)));
            }
            final List<Keyframe> frames = new ArrayList<>();
            for (var entry : value.getAsJsonObject().entrySet()) {
                final float time;
                try {
                    time = Float.parseFloat(entry.getKey());
                } catch (NumberFormatException ignored) {
                    return null;
                }
                final Vector vector = Vector.parse(entry.getValue());
                if (!Float.isFinite(time) || time < 0F || vector == null) {
                    return null;
                }
                frames.add(new Keyframe(time, vector));
            }
            if (frames.isEmpty()) {
                return null;
            }
            frames.sort(Comparator.comparingDouble(Keyframe::time));
            return new Channel(List.copyOf(frames));
        }

        private float lastFrame() {
            return this.keyframes.getLast().time;
        }

        private Vec3 sample(final float time, final Scope scope) {
            Keyframe previous = this.keyframes.getFirst();
            for (int i = 1; i < this.keyframes.size(); i++) {
                final Keyframe next = this.keyframes.get(i);
                if (time < next.time) {
                    final float fraction = Math.clamp((time - previous.time) / (next.time - previous.time), 0F, 1F);
                    return previous.value.evaluate(scope).interpolate(next.value.evaluate(scope), fraction);
                }
                previous = next;
            }
            return previous.value.evaluate(scope);
        }

    }

}
