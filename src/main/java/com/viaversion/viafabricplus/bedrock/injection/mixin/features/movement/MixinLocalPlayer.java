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
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockPlayerPosture;
import com.mojang.authlib.GameProfile;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.PlayerPredictionPayload;
import com.viaversion.viafabricplus.bedrock.input.BedrockMovementEffects;
import com.viaversion.viafabricplus.bedrock.input.BedrockVehiclePredictions;
import com.viaversion.viafabricplus.bedrock.input.VehiclePredictionPayload;
import com.viaversion.viafabricplus.bedrock.movement.BedrockFluidPhysics;
import com.viaversion.viafabricplus.bedrock.movement.BedrockFlightPhysics;
import com.viaversion.viafabricplus.bedrock.movement.BedrockPlayerPosture;
import com.viaversion.viafabricplus.bedrock.movement.BedrockClimbingPhysics;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.Vec2;
import net.raphimc.viabedrock.api.model.PlayerPrediction;
import net.raphimc.viabedrock.api.model.PlayerPosture;
import net.raphimc.viabedrock.api.model.SneakingInputState;
import net.raphimc.viabedrock.protocol.model.Position3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class MixinLocalPlayer extends AbstractClientPlayer implements IBedrockPlayerPosture {

    @WrapWithCondition(method = "onSyncedDataUpdated", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;startUsingItem(Lnet/minecraft/world/InteractionHand;)V"))
    private boolean retainNativeLocalUseStart(final LocalPlayer player, final InteractionHand hand) {
        return !BedrockInputPermissions.isBedrockConnection();
    }

    @WrapWithCondition(method = "onSyncedDataUpdated", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;stopUsingItem()V"))
    private boolean retainNativeLocalUseStop(final LocalPlayer player) {
        // Native active use belongs to the local cycle, separately from ActorDataFlagComponent.
        return !BedrockInputPermissions.isBedrockConnection();
    }

    @Shadow
    public ClientInput input;

    @Unique
    private boolean viaFabricPlusBedrock$wasSwimming;

    @Unique
    private boolean viaFabricPlusBedrock$inputInWater;

    @Unique
    private boolean viaFabricPlusBedrock$groundJump;

    @Unique
    private PlayerPosture viaFabricPlusBedrock$posture = PlayerPosture.STANDING;

    @Unique
    private final SneakingInputState viaFabricPlusBedrock$sneakingInput = new SneakingInputState();

    @Unique
    private float viaFabricPlusBedrock$sneakingScale = 0.3F;

    @Unique
    private float viaFabricPlusBedrock$itemUseScale = 1F;

    @Override
    public PlayerPosture viaFabricPlusBedrock$posture() {
        return this.viaFabricPlusBedrock$posture;
    }

    protected MixinLocalPlayer(final ClientLevel level, final GameProfile profile) {
        super(level, profile);
    }

    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void respectNativeBlockEscapeFlag(final double x, final double z, final CallbackInfo ci) {
        if (!BedrockInputPermissions.isBedrockConnection()) return;
        final var actor = BedrockActorState.state(this.getUUID());
        // Native overlap kernel 0x14901c270 schedules escape only for actor flag 109.
        // Java otherwise replaces horizontal motion whenever a corner overlaps a block.
        if (actor != null && !actor.flags().contains(ActorFlags.PUSH_TOWARDS_CLOSEST_SPACE)) ci.cancel();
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
        this.viaFabricPlusBedrock$inputInWater = this.isInWater();
        this.viaFabricPlusBedrock$groundJump = false;
        this.viaFabricPlusBedrock$itemUseScale = 1F;
        if (BedrockInputPermissions.isBedrockConnection()) {
            final var swiftSneak = this.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SWIFT_SNEAK);
            this.viaFabricPlusBedrock$sneakingScale = this.viaFabricPlusBedrock$sneakingInput.advance(this.viaFabricPlusBedrock$posture,
                    EnchantmentHelper.getItemEnchantmentLevel(swiftSneak, this.getItemBySlot(EquipmentSlot.LEGS)));
        }
    }

    @Override
    public void jumpFromGround() {
        if (BedrockClimbingPhysics.applies((LocalPlayer) (Object) this)) {
            return;
        }
        super.jumpFromGround();
        this.viaFabricPlusBedrock$groundJump = BedrockInputPermissions.isBedrockConnection();
    }

    @ModifyReturnValue(method = "isMovingSlowly", at = @At("RETURN"))
    private boolean usePreviousNativePostureForInput(final boolean movingSlowly) {
        // MoveInput scales input before this frame's posture trigger runs.
        return BedrockInputPermissions.isBedrockConnection()
                ? this.viaFabricPlusBedrock$posture.slowsMovementInput(this.input.keyPresses.shift(), this.getAbilities().flying,
                        this.viaFabricPlusBedrock$inputInWater)
                : movingSlowly;
    }

    @ModifyExpressionValue(method = "modifyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double useNativeSneakingScale(final double javaScale) {
        if (!BedrockInputPermissions.isBedrockConnection()) {
            return javaScale;
        }
        return this.viaFabricPlusBedrock$sneakingScale;
    }

    @ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
    private float applyItemUseAfterNativePosture(final float javaScale) {
        return BedrockInputPermissions.isBedrockConnection() ? 1F : javaScale;
    }

    @WrapOperation(method = "modifyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;modifyInputSpeedForSquareMovement(Lnet/minecraft/world/phys/Vec2;)Lnet/minecraft/world/phys/Vec2;"))
    private Vec2 retainNativeNormalizedInput(final Vec2 input, final Operation<Vec2> original) {
        if (!BedrockInputPermissions.isBedrockConnection()) {
            return original.call(input);
        }
        // Core translates the squared native modifier into USE_EFFECTS.
        // Native applies it after posture input and clears it after the frame.
        this.viaFabricPlusBedrock$itemUseScale = this.isUsingItem() && !this.isPassenger()
                ? this.getUseItem().getOrDefault(DataComponents.USE_EFFECTS, UseEffects.DEFAULT).speedMultiplier() : 1F;
        return input.scale(this.viaFabricPlusBedrock$itemUseScale);
    }

    @ModifyExpressionValue(method = "shouldStopSwimSprinting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;hasForwardImpulse()Z"))
    private boolean retainSprintUntilSwimmingStops(final boolean forward) {
        // Native checks the previous swimming state before updating this frame's pose.
        return forward || BedrockInputPermissions.isBedrockConnection();
    }

    @Inject(method = "applyInput", at = @At("RETURN"))
    private void updateSwimmingBeforeTravel(final CallbackInfo ci) {
        if (BedrockInputPermissions.isBedrockConnection()) {
            final PlayerPosture.Space space = BedrockPlayerPosture.space(this);
            if (this.viaFabricPlusBedrock$wasSwimming && !space.standing()) {
                this.setSwimming(true);
            } else {
                super.updateSwimming();
            }
            final boolean breathingInAir = this.level().getBlockState(BlockPos.containing(this.getEyePosition(0F))).isAir();
            if (!this.input.hasForwardImpulse()) {
                this.setSwimming(false);
            } else if (this.viaFabricPlusBedrock$wasSwimming && breathingInAir
                    && !BedrockFluidPhysics.canRemainSwimmingAtSurface(this.getLookAngle())
                    && space.standing()) {
                this.setSwimming(false);
            } else if (!this.viaFabricPlusBedrock$wasSwimming && this.isSwimming()) {
                final boolean airAboveBodyCenter = this.level().getBlockState(BedrockFluidPhysics.aboveBodyCenter(this.getBoundingBox())).isAir();
                if (!BedrockFluidPhysics.canStartSwimming(this.getLookAngle().y, breathingInAir, airAboveBodyCenter)) {
                    this.setSwimming(false);
                }
            }
            this.viaFabricPlusBedrock$posture = new PlayerPosture(this.isSwimming(),
                    this.viaFabricPlusBedrock$posture.crawling(), this.viaFabricPlusBedrock$posture.sneaking()).next(space,
                    new PlayerPosture.Input(this.input.keyPresses.shift(),
                            this.getAbilities().flying,
                            this.isPassenger() || this.isSpectator() || this.isFallFlying() || this.isAutoSpinAttack(),
                            this.isInWater(), this.xxa * this.xxa + this.zza * this.zza, true));
            this.setSwimming(this.viaFabricPlusBedrock$posture.swimming());
            this.setShiftKeyDown(this.viaFabricPlusBedrock$posture.sneaking());
        }
    }

    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private boolean replaceJavaVerticalFlightInput(final LocalPlayer player, final Vec3 motion) {
        return !BedrockFlightPhysics.applies(player);
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;aiStep()V"))
    private void applyNativeFlightInput(final CallbackInfo ci) {
        BedrockFlightPhysics.applyInput((LocalPlayer) (Object) this);
    }

    @Inject(method = "sendChanges", at = @At("RETURN"))
    private void sendBedrockPrediction(final CallbackInfo ci) {
        final LocalPlayer player = (LocalPlayer) (Object) this;
        if (!BedrockInputPermissions.isBedrockConnection() || !player.connection.hasClientLoaded()
                || !ClientPlayNetworking.canSend(PlayerPredictionPayload.TYPE)) {
            return;
        }
        final long frame = BedrockMovementEffects.completeFrame();
        if (frame < 0) {
            return;
        }
        final Vec3 motion = player.getDeltaMovement();
        ClientPlayNetworking.send(new PlayerPredictionPayload(new PlayerPrediction(frame,
                new Position3f((float) player.getX(), (float) player.getY(), (float) player.getZ()),
                new Position3f((float) motion.x, (float) motion.y, (float) motion.z),
                this.viaFabricPlusBedrock$posture, player.horizontalCollision, player.verticalCollision, this.viaFabricPlusBedrock$groundJump,
                this.viaFabricPlusBedrock$inputInWater, this.viaFabricPlusBedrock$itemUseScale)));
        final var vehicle = BedrockVehiclePredictions.capture(player, frame);
        if (vehicle != null) {
            ClientPlayNetworking.send(new VehiclePredictionPayload(vehicle));
        }
    }

    @Shadow
    protected abstract boolean isSprintingPossible(final boolean allowedInShallowWater);

    @Redirect(method = {"shouldStopRunSprinting", "canStartSprinting"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSprintingPossible(Z)Z"))
    private boolean allowNonSwimWaterSprinting(final LocalPlayer instance, final boolean allowedInShallowWater) {
        return this.isSprintingPossible(allowedInShallowWater || BedrockInputPermissions.isBedrockConnection());
    }

}
