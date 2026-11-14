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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.movement.BedrockFluidPhysics;
import com.viaversion.viafabricplus.bedrock.movement.BedrockAirMovement;
import com.viaversion.viafabricplus.bedrock.movement.BedrockGroundState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
public abstract class MixinEntity {

    @Shadow
    protected Vec3 stuckSpeedMultiplier;

    @Definition(id = "movementLength", local = @Local(type = double.class, ordinal = 0))
    @Expression("movementLength > ?")
    @ModifyExpressionValue(method = "move", at = @At("MIXINEXTRAS:EXPRESSION"), require = 1, allow = 1)
    private boolean retainNativeSmallDisplacement(final boolean aboveCutoff, @Local(ordinal = 0) final double movementLength) {
        // Collision has already resolved the request. Java's length gate must not erase native drift.
        return aboveCutoff || (Object) this instanceof LocalPlayer player
                && BedrockAirMovement.applies(player) && movementLength > 0D;
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZZLnet/minecraft/world/phys/Vec3;)V"))
    private void finalizeNativeGround(final Entity entity, final boolean ground, final boolean horizontalCollision, final Vec3 movement,
                                      final Operation<Void> original, @Local(argsOnly = true) final Vec3 requested) {
        final boolean nativeGround = entity instanceof LocalPlayer player && BedrockGroundState.applies(player)
                ? BedrockGroundState.ground(entity.onGround(), (float) requested.y, (float) movement.y) : ground;
        original.call(entity, nativeGround, horizontalCollision, movement);
    }

    @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isUnderWater()Z"), require = 1, allow = 1)
    private boolean useCurrentNativeSwimmingHead(final Entity entity, final Operation<Boolean> original) {
        // The native trigger sees this frame's breathing point before travel. Java's cached eye flag is one move old.
        return entity instanceof LocalPlayer && BedrockInputPermissions.isBedrockConnection()
                ? BedrockFluidPhysics.isHeadInWater(entity.level(), entity.getEyePosition()) : original.call(entity);
    }

    @ModifyReturnValue(method = "isInLava", at = @At("RETURN"), require = 1)
    private boolean useNativeLavaTravelContact(final boolean javaContact) {
        return (Object) this instanceof LocalPlayer player && BedrockGroundState.applies(player)
                ? BedrockFluidPhysics.isInLava(player.level(), player.getBoundingBox()) : javaContact;
    }

    @Redirect(method = "makeStuckInBlock", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;stuckSpeedMultiplier:Lnet/minecraft/world/phys/Vec3;", opcode = Opcodes.PUTFIELD))
    private void prioritySlowestMovementMultiplier(final Entity instance, final Vec3 value) {
        if (ViaFabricPlus.api().targetVersion().equals(BedrockProtocolVersion.BEDROCK_LATEST) && this.stuckSpeedMultiplier != Vec3.ZERO) {
            this.stuckSpeedMultiplier = new Vec3(Math.min(this.stuckSpeedMultiplier.x, value.x), Math.min(this.stuckSpeedMultiplier.y, value.y), Math.min(this.stuckSpeedMultiplier.z, value.z));
        } else {
            this.stuckSpeedMultiplier = value;
        }
    }

    // Bedrock ignores the box a vehicle would apply to its passengers
    @ModifyExpressionValue(method = "getFluidInteractionBox", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getVehicle()Lnet/minecraft/world/entity/Entity;"))
    private Entity skipPassengerChanges(final Entity vehicle) {
        return BedrockInputPermissions.isBedrockConnection() ? null : vehicle;
    }

    // Keep the vertical inset symmetric without inverting short swimming boxes.
    @ModifyReturnValue(method = "getFluidInteractionBox", at = @At("RETURN"))
    private @Nullable AABB inflateFluidInteractionBox(final @Nullable AABB box) {
        if (box != null && BedrockInputPermissions.isBedrockConnection()) {
            return BedrockFluidPhysics.interactionBox(box);
        } else {
            return box;
        }
    }

}
