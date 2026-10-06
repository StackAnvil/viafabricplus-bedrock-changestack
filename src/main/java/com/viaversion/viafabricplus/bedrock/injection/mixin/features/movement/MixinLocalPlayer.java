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

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.authlib.GameProfile;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.PlayerPredictionPayload;
import com.viaversion.viafabricplus.bedrock.movement.BedrockFluidPhysics;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.PlayerPrediction;
import net.raphimc.viabedrock.protocol.model.Position3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class MixinLocalPlayer extends AbstractClientPlayer {

    @Shadow
    public ClientInput input;

    @Unique
    private boolean viaFabricPlusBedrock$wasSwimming;

    @Unique
    private boolean viaFabricPlusBedrock$groundJump;

    protected MixinLocalPlayer(final ClientLevel level, final GameProfile profile) {
        super(level, profile);
    }

    @Override
    public void updateSwimming() {
        if (!BedrockInputPermissions.isBedrockConnection()) {
            super.updateSwimming();
        }
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void rememberPreviousSwimming(final CallbackInfo ci) {
        this.viaFabricPlusBedrock$wasSwimming = this.isSwimming();
        this.viaFabricPlusBedrock$groundJump = false;
    }

    @Override
    public void jumpFromGround() {
        super.jumpFromGround();
        this.viaFabricPlusBedrock$groundJump = BedrockInputPermissions.isBedrockConnection();
    }

    @ModifyExpressionValue(method = "isMovingSlowly", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isVisuallyCrawling()Z"))
    private boolean ignoreSwimmingExitPose(final boolean crawling) {
        // Java updates the visual pose after travel, so a surface exit can look like crawling for one frame.
        return crawling && !(BedrockInputPermissions.isBedrockConnection() && this.viaFabricPlusBedrock$wasSwimming);
    }

    @ModifyExpressionValue(method = "shouldStopSwimSprinting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;hasForwardImpulse()Z"))
    private boolean retainSprintUntilSwimmingStops(final boolean forward) {
        // Native checks the previous swimming state before updating this frame's pose.
        return forward || BedrockInputPermissions.isBedrockConnection();
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;aiStep()V"))
    private void updateSwimmingBeforeTravel(final CallbackInfo ci) {
        if (BedrockInputPermissions.isBedrockConnection()) {
            if (this.viaFabricPlusBedrock$wasSwimming && !this.canPlayerFitWithinBlocksAndEntitiesWhen(Pose.STANDING)) {
                // Native cannot leave the swimming pose until its standing-space probe is clear.
                this.setSwimming(true);
                return;
            }
            super.updateSwimming();
            final boolean breathingInAir = this.level().getBlockState(BlockPos.containing(this.getEyePosition(0F))).isAir();
            if (!this.input.hasForwardImpulse()) {
                this.setSwimming(false);
            } else if (this.viaFabricPlusBedrock$wasSwimming && breathingInAir
                    && !BedrockFluidPhysics.canRemainSwimmingAtSurface(this.getLookAngle())
                    && this.canPlayerFitWithinBlocksAndEntitiesWhen(Pose.STANDING)) {
                this.setSwimming(false);
            } else if (!this.viaFabricPlusBedrock$wasSwimming && this.isSwimming()) {
                final boolean airAboveBodyCenter = this.level().getBlockState(BedrockFluidPhysics.aboveBodyCenter(this.getBoundingBox())).isAir();
                if (!BedrockFluidPhysics.canStartSwimming(this.getLookAngle().y, breathingInAir, airAboveBodyCenter)) {
                    this.setSwimming(false);
                }
            }
        }
    }

    @Inject(method = "sendChanges", at = @At("RETURN"))
    private void sendBedrockPrediction(final CallbackInfo ci) {
        final LocalPlayer player = (LocalPlayer) (Object) this;
        if (!BedrockInputPermissions.isBedrockConnection() || !player.connection.hasClientLoaded()
                || !ClientPlayNetworking.canSend(PlayerPredictionPayload.TYPE)) {
            return;
        }
        final Vec3 motion = player.getDeltaMovement();
        ClientPlayNetworking.send(new PlayerPredictionPayload(new PlayerPrediction(
                new Position3f((float) player.getX(), (float) player.getY(), (float) player.getZ()),
                new Position3f((float) motion.x, (float) motion.y, (float) motion.z),
                player.isSwimming(), player.horizontalCollision, player.verticalCollision, this.viaFabricPlusBedrock$groundJump)));
    }

    @Shadow
    protected abstract boolean isSprintingPossible(final boolean allowedInShallowWater);

    @Redirect(method = {"shouldStopRunSprinting", "canStartSprinting"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSprintingPossible(Z)Z"))
    private boolean allowNonSwimWaterSprinting(final LocalPlayer instance, final boolean allowedInShallowWater) {
        return this.isSprintingPossible(allowedInShallowWater || BedrockInputPermissions.isBedrockConnection());
    }

}
