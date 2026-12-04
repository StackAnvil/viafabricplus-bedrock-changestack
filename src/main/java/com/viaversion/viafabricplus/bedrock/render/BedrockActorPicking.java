/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockRenderingMetadata;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import net.raphimc.viabedrock.api.model.NativeActorAttack;
import net.raphimc.viabedrock.api.model.NativeActorPickingMessage;
import net.raphimc.viabedrock.api.util.BedrockTrigonometry;
import net.raphimc.viabedrock.protocol.model.Position3f;

import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Negotiated picking targets on the current connection; actor physics stay untouched. */
public final class BedrockActorPicking {
    private static final BedrockActorPickingState STATE = new BedrockActorPickingState();
    /** Native pulls the peeking face of a shulker's box this far toward its attached face. */
    static final double SHULKER_FACE_INSET = .02D;
    private static final NativePickingEye EYE = new NativePickingEye();
    private static Entity eyeEntity;
    private static boolean pickingEye;
    private static boolean physicalBoxes;

    private BedrockActorPicking() {}

    public static void accept(final Connection connection, final NativeActorPickingMessage message) {
        final long receivedGeneration = STATE.generation();
        Minecraft.getInstance().execute(() -> {
            final var listener = Minecraft.getInstance().getConnection();
            if (STATE.generation() == receivedGeneration && connection.isConnected()
                    && listener != null && listener.getConnection() == connection) {
                STATE.accept(receivedGeneration, message, BedrockActorState::lifetime, listener.getLocalGameProfile().id());
            }
        });
    }

    /**
     * Proxies snap to the newest server position, but native picks the actor where it is drawn. Paired BDS 1.26.60.5
     * runs drove a husk across a fixed ray at 0.1 block per tick and logged the server position of every hit: native
     * hits trailed the server by 0.5 block, and unshifted proxies by 0.2 block. Shifting each part by its owner's
     * interpolation lag (drawn position minus the last received position) closes that difference.
     */
    public static AABB bounds(final Entity proxy) {
        final var snapshot = STATE.proxyOwner(proxy.getUUID(), BedrockActorState::lifetime);
        final var part = STATE.part(proxy.getUUID(), BedrockActorState::lifetime);
        if (snapshot == null || part == null) return null;
        final Entity owner = owner(proxy);
        if (owner instanceof Shulker shulker) {
            return shulkerBounds(shulker.getBoundingBox(), shulker.getAttachFace().getOpposite());
        }
        if (owner == null || owner == proxy) {
            return pickedBounds(bounds(proxy.getX(), proxy.getY(), proxy.getZ(), part), snapshot.reachPadding(), physicalBoxes);
        }
        final float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return pickedBounds(drawnBounds(proxy.position(), owner.getPosition(partialTick), owner.getPositionCodec().getBase(), part),
                snapshot.reachPadding(), physicalBoxes);
    }

    /**
     * Native picking drops the 0.1 block padding while the block ray finds a block within block reach. Paired BDS
     * 1.26.66.1 runs with a husk 4 blocks ahead of the eye: with nothing behind it, native hit at yaw 6.3 and missed at
     * 6.4 (padded edge 6.34). With a block 4.5 blocks ahead, it hit at 4.6 and missed at 4.7 (unpadded edge 4.63), and
     * the top edge moved from the padded -6.03 to the unpadded -4.33 degrees of pitch. The floor block below the ray
     * switched the rule at the block-center reach: a yaw 5.5 ray kept the padding at 16 degrees of pitch, whose floor
     * block center is 6.44 blocks away, and lost it at 17 degrees (5.52 blocks). A survival player with a block 3.5
     * blocks away, beyond entity reach, also lost the padding.
     */
    static AABB pickedBounds(final AABB padded, final float padding, final boolean blockInReach) {
        return blockInReach ? padded.deflate(padding) : padded;
    }

    /**
     * Native picks a shulker by Java's peek box, not by its synced 0.6 by 1.8 default size, with the peeking face
     * 0.02 blocks closer. Paired BDS 1.26.66.1 probes hovered the top of a shulker on the floor and read the hit
     * point: native hit 101.98 with the shell closed and 102.1861 at peek 30, where Java's box reaches 102.0 and
     * 102.2061. The values between them (102.0045, 102.0345, 102.0755, 102.1264) follow Java's peek animation of 0.05
     * per tick, and the sides stayed at the block faces. Native never pads this box: with no block behind a raised
     * shulker, a level ray hit its front face at 24.0001 and its side edge between 7.8 and 8.4 degrees of yaw (unpadded
     * 8.13), and missed a ray 0.13 blocks above its top. The probes covered a shulker attached to the floor only.
     */
    static AABB shulkerBounds(final AABB javaBounds, final Direction peek) {
        return javaBounds.contract(peek.getStepX() * SHULKER_FACE_INSET, peek.getStepY() * SHULKER_FACE_INSET,
                peek.getStepZ() * SHULKER_FACE_INSET);
    }

    /**
     * Advance the native picking eye once per tick, after the local player tick that can change the pose. Paired BDS
     * 1.26.66.1 probes held the eye on the top edge of a husk 4 blocks ahead for an eye height between the standing
     * 1.62 and the sneaking 1.27 and pressed sneak. Native hovered the husk 1 tick after the sneak started for edge
     * eye heights down to 1.46, 2 ticks for 1.44 to 1.365, 3 for 1.36 to 1.32, 4 for 1.30, 5 for 1.29, 6 for 1.28 and
     * 7 for 1.275, while Java's eye reached 1.27 in the first tick.
     */
    public static void tickEye(final Entity camera) {
        if (camera != eyeEntity) {
            eyeEntity = camera;
            EYE.reset(camera.getEyeHeight());
            return;
        }
        EYE.tick(camera.getEyeHeight());
    }

    /** The eye position for a pick inside {@link #withPickingEye}, or null to keep Java's. */
    public static Vec3 pickingEye(final Entity entity, final float partialTick) {
        if (!pickingEye || entity != eyeEntity || !nativeCamera(entity)) {
            return null;
        }
        return new Vec3(Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()) + EYE.height(partialTick),
                Mth.lerp(partialTick, entity.zo, entity.getZ()));
    }

    /** Run the crosshair pick from the native picking eye. */
    public static <T> T withPickingEye(final Supplier<T> pick) {
        final boolean previous = pickingEye;
        pickingEye = true;
        try {
            return pick.get();
        } finally {
            pickingEye = previous;
        }
    }

    /** Run one entity pick with the boxes that native uses when the block ray found a block within reach. */
    public static <T> T pickBeforeBlock(final boolean blockInReach, final Supplier<T> pick) {
        final boolean previous = physicalBoxes;
        physicalBoxes = blockInReach;
        try {
            return pick.get();
        } finally {
            physicalBoxes = previous;
        }
    }

    static AABB drawnBounds(final Vec3 proxy, final Vec3 ownerDrawn, final Vec3 ownerReceived,
                            final NativeActorPickingMessage.Part part) {
        final Vec3 drawn = proxy.add(ownerDrawn.subtract(ownerReceived));
        return bounds(drawn.x, drawn.y, drawn.z, part);
    }

    static AABB bounds(final double x, final double y, final double z, final NativeActorPickingMessage.Part part) {
        return new AABB(x - part.widthX() * .5D, y, z - part.widthZ() * .5D,
                x + part.widthX() * .5D, y + part.height(), z + part.widthZ() * .5D);
    }

    public static Entity owner(final Entity proxy) {
        if (proxy instanceof EnderDragonPart part) {
            // Java picks a dragon through its parts; Bedrock attacks the dragon itself.
            return part.parentMob;
        }
        final var snapshot = STATE.proxyOwner(proxy.getUUID(), BedrockActorState::lifetime);
        return snapshot == null ? null : proxy.level().getEntity(snapshot.owner());
    }

    public static Predicate<Entity> filter(final Predicate<Entity> vanilla, final Entity camera, final Vec3 start, final Vec3 end) {
        if (!nativeCamera(camera)) {
            return vanilla;
        }
        return candidate -> {
            final Entity identity = candidate instanceof EnderDragonPart part ? part.parentMob : candidate;
            if (!STATE.eligible(identity.getUUID(), BedrockActorState::lifetime, camera.getUUID(), uuid -> {
                final Entity owner = identity.getUUID().equals(uuid) ? candidate : candidate.level().getEntity(uuid);
                return owner != null && !owner.isRemoved() && vanilla.test(pickedAs(owner));
            })) {
                return false;
            }
            final var snapshot = STATE.proxyOwner(candidate.getUUID(), BedrockActorState::lifetime);
            if (snapshot == null || snapshot.reachPadding() == 0F) {
                return true;
            }
            final AABB bounds = bounds(candidate);
            final boolean padded = !physicalBoxes && !(owner(candidate) instanceof Shulker);
            return bounds != null && withinReach(bounds, padded ? snapshot.reachPadding() : 0F, start, end);
        };
    }

    /** Java never picks a dragon itself, only its parts; native picking still targets the dragon. */
    static Entity pickedAs(final Entity owner) {
        return owner instanceof EnderDragon dragon ? dragon.getSubEntities()[0] : owner;
    }

    static boolean withinReach(final AABB pickedBounds, final float padding, final Vec3 start, final Vec3 end) {
        // Padding changes the reported surface, not the physical candidate's reach. The ray may cross only the
        // padding, so reach is the distance from the eye to the nearest point of the physical box.
        final AABB physical = pickedBounds.deflate(padding);
        final double x = Math.max(Math.max(physical.minX - start.x, 0D), start.x - physical.maxX);
        final double y = Math.max(Math.max(physical.minY - start.y, 0D), start.y - physical.maxY);
        final double z = Math.max(Math.max(physical.minZ - start.z, 0D), start.z - physical.maxZ);
        return x * x + y * y + z * z <= start.distanceToSqr(end);
    }

    public static HitResult filterBlockHit(final HitResult hit, final Vec3 eye, final double reach) {
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return hit;
        }
        final var position = block.getBlockPos();
        final float x = (float) eye.x - (position.getX() + .5F);
        final float y = (float) eye.y - (position.getY() + .5F);
        final float z = (float) eye.z - (position.getZ() + .5F);
        final float range = (float) reach;
        return x * x + y * y + z * z < range * range ? hit
                : BlockHitResult.miss(hit.getLocation(), block.getDirection(), position);
    }

    /** Replace the coordinate-free Java attack with one atomic, negotiated native attack. */
    public static boolean attack(final Entity target) {
        if (!ClientPlayNetworking.canSend(NativeActorAttackPayload.TYPE)) {
            return false;
        }
        final var attack = attack(target, Minecraft.getInstance().hitResult, BedrockActorState::lifetime,
                BedrockActorPicking::owner);
        if (attack == null) {
            return false;
        }
        ClientPlayNetworking.send(new NativeActorAttackPayload(attack));
        return true;
    }

    static NativeActorAttack attack(final Entity target, final HitResult picked, final Function<UUID, UUID> lifetimes,
                                    final Function<Entity, Entity> proxyOwner) {
        if (!(picked instanceof EntityHitResult hit) || hit.getEntity() != target) {
            return null;
        }
        final Entity owner = proxyOwner.apply(target);
        final UUID uuid = owner == null ? target.getUUID() : owner.getUUID();
        final UUID lifetime = lifetimes.apply(uuid);
        if (lifetime == null) {
            return null;
        }
        final var position = hit.getLocation();
        return new NativeActorAttack(target.getId(), uuid, lifetime,
                new Position3f((float) position.x, (float) position.y, (float) position.z));
    }

    public static boolean nativeCamera(final Entity entity) {
        return Minecraft.getInstance().getCameraEntity() == entity
                && (BedrockProtocolVersion.BEDROCK_LATEST.equals(ViaFabricPlus.api().targetVersion())
                || BedrockRenderingMetadata.active());
    }

    public static Vec3 viewDirection(final float pitch, final float yaw) {
        // Native float lookup and angle reduction differ from Java's double-indexed table.
        final float yawRadians = -yaw * .017453292F - (float) Math.PI;
        final float pitchRadians = -pitch * .017453292F;
        final float horizontal = -BedrockTrigonometry.cosine(pitchRadians);
        return new Vec3(horizontal * BedrockTrigonometry.sine(yawRadians),
                BedrockTrigonometry.sine(pitchRadians), horizontal * BedrockTrigonometry.cosine(yawRadians));
    }

    public static void clear() {
        STATE.clear();
    }
}
