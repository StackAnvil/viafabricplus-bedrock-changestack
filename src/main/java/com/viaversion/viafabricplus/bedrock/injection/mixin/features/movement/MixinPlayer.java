/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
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

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.movement.BedrockFluidPhysics;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockPlayerPosture;
import com.viaversion.viafabricplus.bedrock.movement.BedrockPlayerPosture;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class MixinPlayer extends Avatar {

    protected MixinPlayer(final EntityType<? extends LivingEntity> type, final Level level) {
        super(type, level);
    }

    @ModifyReturnValue(method = "getDesiredPose", at = @At("RETURN"))
    private Pose retainNativeCrawlingPose(final Pose desiredPose) {
        if (!((Object) this instanceof LocalPlayer) || !BedrockInputPermissions.isBedrockConnection()
                || (desiredPose != Pose.STANDING && desiredPose != Pose.CROUCHING)) {
            return desiredPose;
        }
        return ((IBedrockPlayerPosture) this).viaFabricPlusBedrock$posture().crawling() ? Pose.SWIMMING : desiredPose;
    }

    @Shadow
    protected abstract boolean canPlayerFitWithinBlocksAndEntitiesWhen(Pose pose);

    @Redirect(method = "updatePlayerPose", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;canPlayerFitWithinBlocksAndEntitiesWhen(Lnet/minecraft/world/entity/Pose;)Z"))
    private boolean useNativePostureSpace(final Player player, final Pose pose) {
        return player instanceof LocalPlayer && BedrockInputPermissions.isBedrockConnection()
                && (pose == Pose.STANDING || pose == Pose.CROUCHING || pose == Pose.SWIMMING)
                ? BedrockPlayerPosture.fits(player, pose) : this.canPlayerFitWithinBlocksAndEntitiesWhen(pose);
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;"))
    private BlockPos modifyWaterAbovePosition(final double x, final double y, final double z) {
        if (BedrockInputPermissions.isBedrockConnection()) {
            return BlockPos.containing(x, y - 0.9, z);
        } else {
            return BlockPos.containing(x, y, z);
        }
    }

    @WrapWithCondition(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", ordinal = 0))
    private boolean preventSwimmingMotionWhenJumping(final Player instance, final Vec3 movement) {
        return !BedrockInputPermissions.isBedrockConnection() || !instance.isJumping();
    }

    @Inject(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getAbilities()Lnet/minecraft/world/entity/player/Abilities;"))
    private void suppressLiquidJumpDuringSwimmingTransition(final Vec3 input, final CallbackInfo ci) {
        if (!BedrockInputPermissions.isBedrockConnection() || !this.isInWater() || !this.isJumping()) {
            return;
        }
        final boolean headInWater = BedrockFluidPhysics.isHeadInWater(this.level(), this.getEyePosition(0F));
        if (BedrockFluidPhysics.shouldSuppressLiquidJump(this.getSwimAmount(1F), this.isSwimming(), headInWater)) {
            this.setDeltaMovement(this.getDeltaMovement().x(), 0, this.getDeltaMovement().z());
        }
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSwimming()Z"))
    private boolean preventSwimmingResurface(final Player instance) {
        if (!BedrockInputPermissions.isBedrockConnection() || !instance.isSwimming()) {
            return instance.isSwimming();
        }

        // Native swimming control requires WasInWater; an airborne swimming pose retains its momentum.
        if (!instance.isInWater()) {
            return false;
        }
        if (instance.getAbilities().flying || instance.isJumping()) {
            return true;
        }
        final boolean breathingInLiquid = this.level().getBlockState(BlockPos.containing(this.getEyePosition(0F))).liquid();
        if (BedrockFluidPhysics.shouldCapSwimming(this.getLookAngle().y, breathingInLiquid)) {
            instance.setDeltaMovement(instance.getDeltaMovement().x(), 0, instance.getDeltaMovement().z());
            return false;
        }

        return true;
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", ordinal = 1))
    private void removeFlySlipperiness(final Player instance, final Vec3 movement, @Local(argsOnly = true) final Vec3 input) {
        if (ViaFabricPlus.api().targetVersion().equals(BedrockProtocolVersion.BEDROCK_LATEST) && input.horizontalDistanceSqr() == 0) {
            instance.setDeltaMovement(new Vec3(0, movement.y, 0));
        } else {
            instance.setDeltaMovement(movement);
        }
    }

}
