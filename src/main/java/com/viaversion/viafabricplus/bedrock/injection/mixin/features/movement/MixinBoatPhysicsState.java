/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.viaversion.viafabricplus.bedrock.input.BedrockBoatInput;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalStateAccess;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractBoat.class)
public abstract class MixinBoatPhysicsState implements PhysicalStateAccess.Boat {
    @Shadow private float outOfControlTicks;
    @Shadow private float deltaRotation;
    @Shadow private boolean inputLeft;
    @Shadow private boolean inputRight;
    @Shadow private boolean inputUp;
    @Shadow private boolean inputDown;
    @Shadow private double waterLevel;
    @Shadow private float landFriction;
    @Shadow private AbstractBoat.Status status;
    @Shadow private AbstractBoat.Status oldStatus;
    @Shadow private double lastYd;
    @Shadow private boolean isAboveBubbleColumn;
    @Shadow private boolean bubbleColumnDirectionIsDown;
    @Shadow private float bubbleMultiplier;
    @Shadow private float bubbleAngle;
    @Shadow private float bubbleAngleO;
    @Shadow @Final private float[] paddlePositions;
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_ID_PADDLE_LEFT;
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_ID_PADDLE_RIGHT;
    @Shadow @Final private static EntityDataAccessor<Integer> DATA_ID_BUBBLE_TIME;

    @Inject(method = "tick", at = @At("HEAD"))
    private void gatherPassengerInputBeforeVehicleMovement(final CallbackInfo ci) {
        BedrockBoatInput.beforeTick((AbstractBoat) (Object) this);
    }

    @Unique private float stackanvil$landSlip = Float.NaN;

    @ModifyExpressionValue(method = "floatBoat", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;landFriction:F", ordinal = 0))
    private float rememberLandSlip(final float slip) {
        this.stackanvil$landSlip = slip;
        return slip;
    }

    @Inject(method = "floatBoat", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;setDeltaMovement(DDD)V", ordinal = 0, shift = At.Shift.AFTER))
    private void applyNativeLandFriction(final CallbackInfo ci) {
        final AbstractBoat boat = (AbstractBoat) (Object) this;
        if (this.status != AbstractBoat.Status.ON_LAND || Float.isNaN(this.stackanvil$landSlip) || !BedrockBoatInput.nativeLandPhysics(boat)) return;
        final float friction = BedrockBoatInput.landFriction(this.stackanvil$landSlip);
        final var motion = boat.getDeltaMovement();
        boat.setDeltaMovement(motion.x * friction, motion.y, motion.z * friction);
        this.deltaRotation *= friction;
    }

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 0.04F))
    private float nativeLandForwardForce(final float force) {
        return this.stackanvil$nativeLand() ? BedrockBoatInput.landForwardForce(this.stackanvil$landSlip) : force;
    }

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 0.005F, ordinal = 0))
    private float nativeLandTurnForce(final float force) {
        return this.stackanvil$nativeLand() ? BedrockBoatInput.landTurnForce(this.stackanvil$landSlip) : force;
    }

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 0.005F, ordinal = 1))
    private float nativeLandReverseForce(final float force) {
        return this.stackanvil$nativeLand() ? BedrockBoatInput.landReverseForce(this.stackanvil$landSlip) : force;
    }

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 1.0F))
    private float nativeLandTurnRate(final float rate) {
        return this.stackanvil$nativeLand()
                ? BedrockBoatInput.landTurnRate(this.stackanvil$landSlip, ((AbstractBoat) (Object) this).getDeltaMovement().horizontalDistance()) : rate;
    }

    @Unique
    private boolean stackanvil$nativeLand() {
        return this.status == AbstractBoat.Status.ON_LAND && !Float.isNaN(this.stackanvil$landSlip)
                && BedrockBoatInput.nativeLandPhysics((AbstractBoat) (Object) this);
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;push(Lnet/minecraft/world/entity/Entity;)V"))
    private boolean leaveTheLocalPlayerBesideTheHull(final AbstractBoat boat, final Entity entity) {
        return BedrockBoatInput.pushes(entity);
    }

    @Override
    public void captureBoatPhysics(final PhysicalState.Builder state) {
        final var data = ((AbstractBoat) (Object) this).getEntityData();
        state.capture(Field.PADDLE_LEFT, data.get(DATA_ID_PADDLE_LEFT), value -> data.set(DATA_ID_PADDLE_LEFT, value));
        state.capture(Field.PADDLE_RIGHT, data.get(DATA_ID_PADDLE_RIGHT), value -> data.set(DATA_ID_PADDLE_RIGHT, value));
        state.capture(Field.BUBBLE_TIME, data.get(DATA_ID_BUBBLE_TIME), value -> data.set(DATA_ID_BUBBLE_TIME, value));
        state.capture(Field.PADDLE_POSITION_LEFT, this.paddlePositions[0], value -> this.paddlePositions[0] = value);
        state.capture(Field.PADDLE_POSITION_RIGHT, this.paddlePositions[1], value -> this.paddlePositions[1] = value);
        state.capture(Field.OUT_OF_CONTROL_TICKS, this.outOfControlTicks, value -> this.outOfControlTicks = value);
        state.capture(Field.DELTA_ROTATION, this.deltaRotation, value -> this.deltaRotation = value);
        state.capture(Field.INPUT_LEFT, this.inputLeft, value -> this.inputLeft = value);
        state.capture(Field.INPUT_RIGHT, this.inputRight, value -> this.inputRight = value);
        state.capture(Field.INPUT_UP, this.inputUp, value -> this.inputUp = value);
        state.capture(Field.INPUT_DOWN, this.inputDown, value -> this.inputDown = value);
        state.capture(Field.WATER_LEVEL, this.waterLevel, value -> this.waterLevel = value);
        state.capture(Field.LAND_FRICTION, this.landFriction, value -> this.landFriction = value);
        state.capture(Field.STATUS, this.status, value -> this.status = value);
        state.capture(Field.OLD_STATUS, this.oldStatus, value -> this.oldStatus = value);
        state.capture(Field.LAST_YD, this.lastYd, value -> this.lastYd = value);
        state.capture(Field.IS_ABOVE_BUBBLE_COLUMN, this.isAboveBubbleColumn, value -> this.isAboveBubbleColumn = value);
        state.capture(Field.BUBBLE_COLUMN_DIRECTION_IS_DOWN, this.bubbleColumnDirectionIsDown, value -> this.bubbleColumnDirectionIsDown = value);
        state.capture(Field.BUBBLE_MULTIPLIER, this.bubbleMultiplier, value -> this.bubbleMultiplier = value);
        state.capture(Field.BUBBLE_ANGLE, this.bubbleAngle, value -> this.bubbleAngle = value);
        state.capture(Field.BUBBLE_ANGLE_O, this.bubbleAngleO, value -> this.bubbleAngleO = value);
    }

    @Override
    public float angularVelocity() {
        return this.deltaRotation;
    }

    @Override
    public void correctAngularVelocity(final float value) {
        this.deltaRotation = value;
    }

    private enum Field {
        PADDLE_LEFT, PADDLE_RIGHT, BUBBLE_TIME, PADDLE_POSITION_LEFT, PADDLE_POSITION_RIGHT,
        OUT_OF_CONTROL_TICKS, DELTA_ROTATION, INPUT_LEFT, INPUT_RIGHT, INPUT_UP, INPUT_DOWN, WATER_LEVEL, LAND_FRICTION, STATUS, OLD_STATUS, LAST_YD, IS_ABOVE_BUBBLE_COLUMN, BUBBLE_COLUMN_DIRECTION_IS_DOWN, BUBBLE_MULTIPLIER, BUBBLE_ANGLE, BUBBLE_ANGLE_O
    }
}
