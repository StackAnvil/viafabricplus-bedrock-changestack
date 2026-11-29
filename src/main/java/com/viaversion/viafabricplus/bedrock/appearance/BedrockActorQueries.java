/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Mule;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.animal.equine.ZombieHorse;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.NativeActorMessage;
import net.raphimc.viabedrock.api.model.NativeActorIntegerQueries;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;

/** Immutable live actor inputs shared by animation frames and attached particle contexts. */
public final class BedrockActorQueries {
    private BedrockActorQueries() {}

    public static Map<String, Object> sample(final Entity actor, final NativeActorMessage.Snapshot state,
                                              final Map<String, ?> rendered) {
        final Map<String, Object> queries = new HashMap<>(rendered);
        queries.remove("has_target");
        queries.remove("has_head_gear");
        queries.remove("is_riding_any_entity_of_type");
        NativeActorIntegerQueries.names().forEach(queries::remove);
        queries.putAll(nativeState(state));
        queries.put("is_emoting", isEmoting(actor.getUUID(), state));
        queries.put("is_alive", actor.isAlive());
        queries.put("is_on_ground", actor.onGround());
        queries.put("is_in_water", actor.isInWater());
        queries.put("ground_speed", groundSpeed(actor.getDeltaMovement()));
        queries.put("is_riding", actor.isPassenger());
        queries.putAll(equipmentAndVehicle(actor));
        // Native queries read the actor's status flags. Java state only stands in where no native snapshot exists and for
        // the local player, whose flags Java predicts. A native custom actor can use a non-living Java carrier.
        if (actor instanceof LivingEntity living && (state == null || state.localPlayer())) {
            queries.put("is_sneaking", living.isShiftKeyDown());
            queries.put("is_swimming", living.isSwimming());
            queries.put("is_gliding", living.isFallFlying());
            queries.put("is_sleeping", living.isSleeping());
            queries.put("is_using_item", living.isUsingItem());
        } else if (state == null) {
            queries.put("is_sneaking", actor.isShiftKeyDown());
            queries.put("is_swimming", actor.isSwimming());
        }
        return Map.copyOf(queries);
    }

    /**
     * Entity state that target 1.26.60.5 queries read from the actor itself. Values are captured now, so query closures
     * do not retain the entity.
     */
    public static Map<String, Object> actorMotion(final Entity actor, final float partial) {
        final Map<String, Object> queries = new HashMap<>();
        // query.has_rider (0x142cb80d0) tests whether the actor carries passengers.
        queries.put("has_rider", actor.isVehicle());
        // query.time_of_day (0x142cc8b80) is fmod(time + 6000, 24000) / 24000, so midnight is 0 and noon 0.5.
        if (actor.level() != null) queries.put("time_of_day", (actor.level().getOverworldClockTime() + 6000L) % 24000L / 24000F);
        // query.vertical_speed (0x142cb3b80) is the actor's vertical motion in blocks per second.
        queries.put("vertical_speed", (float) actor.getDeltaMovement().y * 20F);
        final float pitch = Mth.rotLerp(partial, actor.xRotO, actor.getXRot());
        final float yaw = Mth.rotLerp(partial, actor.yRotO, actor.getYRot());
        final boolean wither = actor instanceof WitherBoss;
        final float[] witherPitch = wither ? ((WitherBoss) actor).getHeadXRots().clone() : new float[2];
        final float[] witherYaw = wither ? ((WitherBoss) actor).getHeadYRots().clone() : new float[2];
        // query.head_x_rotation (0x142cb53a0): index 0 is the interpolated pitch, 1 and 2 are the wither's side heads.
        queries.put("head_x_rotation", (BedrockActorAnimation.Query) args -> headIndex(args) == 0 ? pitch
                : wither && (headIndex(args) == 1 || headIndex(args) == 2) ? witherPitch[headIndex(args) - 1] : 0F);
        if (equine(actor) && actor instanceof LivingEntity living) {
            // Equine actors return the head yaw relative to the body, clamped to the argument.
            final float relative = Mth.wrapDegrees(Mth.rotLerp(partial, living.yHeadRotO, living.yHeadRot)
                    - Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot));
            queries.put("head_y_rotation", (BedrockActorAnimation.Query) args -> args.size() == 1
                    && args.getFirst() instanceof Number limit ? Math.clamp(relative, -Math.abs(limit.floatValue()), Math.abs(limit.floatValue())) : 0F);
        } else {
            // Other actors read a head index like query.head_x_rotation.
            queries.put("head_y_rotation", (BedrockActorAnimation.Query) args -> headIndex(args) == 0 ? yaw
                    : wither && (headIndex(args) == 1 || headIndex(args) == 2) ? witherYaw[headIndex(args) - 1] : 0F);
        }
        return Map.copyOf(queries);
    }

    /** The truncated head index of a single numeric argument, or -1 for any other argument list. */
    private static int headIndex(final List<Object> args) {
        return args.size() == 1 && args.getFirst() instanceof Number index ? (int) index.floatValue() : -1;
    }

    /** Target 1.26.60.5 ActorType.EquineAnimal (0x205300) covers horses, donkeys and mules, not llamas or camels. */
    private static boolean equine(final Entity actor) {
        return actor instanceof Horse || actor instanceof Donkey || actor instanceof Mule
                || actor instanceof SkeletonHorse || actor instanceof ZombieHorse;
    }

    /** Capture equipment and native vehicle identity without retaining entities in query closures. */
    public static Map<String, Object> equipmentAndVehicle(final Entity actor) {
        final Map<String, Object> queries = new HashMap<>();
        if (actor instanceof LivingEntity living)
            queries.put("has_head_gear", !living.getItemBySlot(EquipmentSlot.HEAD).isEmpty());
        final Entity vehicle = actor.getVehicle();
        final var state = vehicle == null ? null : BedrockActorState.state(vehicle.getUUID());
        if (vehicle == null || state != null && !state.identifier().isEmpty()) {
            final String identifier = vehicle == null ? "" : state.identifier();
            queries.put("is_riding_any_entity_of_type", (BedrockActorAnimation.Query) arguments ->
                    !identifier.isEmpty() && arguments.stream().anyMatch(identifier::equals));
        }
        return Map.copyOf(queries);
    }

    /** Refresh native metadata even when the actor has not produced another render frame. */
    public static Map<String, Object> nativeState(final NativeActorMessage.Snapshot state) {
        final Map<String, Object> queries = new HashMap<>();
        queries.putAll(NativeActorIntegerQueries.values(state == null ? null : state.integerMetadata()));
        final Set<ActorFlags> flags = state == null ? Set.of() : state.flags();
        if (state != null && state.targetId() != null) queries.put("has_target", state.targetId() != 0);
        NativeActorFlagQueries.put(queries, flags);
        queries.put("is_riding", flags.contains(ActorFlags.RIDING));
        // Target 1.26.60.5 query.model_scale (0x142cbfaa0) returns the render scale, which follows the actor's SCALE data.
        queries.put("model_scale", state == null ? 1F : state.scale());
        final Map<String, Object> properties = state == null ? Map.of() : state.properties();
        queries.put("variant", state == null ? 0 : state.variant());
        queries.put("mark_variant", state == null ? 0 : state.markVariant());
        // Target 1.26.60.5 query.property logs and returns 0 for a non-string or unknown name instead of failing.
        queries.put("property", (BedrockActorAnimation.Query) args -> args.size() != 1 || !(args.getFirst() instanceof String name)
                ? 0F : properties.getOrDefault(name, 0F));
        queries.put("has_property", (BedrockActorAnimation.Query) args -> !args.isEmpty()
                && properties.containsKey(String.valueOf(args.getFirst())));
        queries.put("spellcolor", state == null || state.spellColor() == null ? BedrockMolangColor.ZERO
                : BedrockMolangColor.fromArgb(state.spellColor()));
        return Map.copyOf(queries);
    }

    /** Native metadata and accepted emote playback both contribute current actor status. */
    public static boolean isEmoting(final UUID actor, final NativeActorMessage.Snapshot state) {
        // Local playback cancels before the server necessarily clears its metadata flag.
        return actor != null && BedrockEmotePlayback.playing(actor)
                || state != null && !state.localPlayer() && state.flags().contains(ActorFlags.EMOTING);
    }

    public static float groundSpeed(final Vec3 movement) {
        final float x = (float) movement.x * 20F, y = (float) movement.y * 20F, z = (float) movement.z * 20F;
        return (float) Math.sqrt(z * z + (y * y + x * x));
    }
}
