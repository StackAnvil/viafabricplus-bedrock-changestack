/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

/** Each layer contributes its own typed fields, including fields private to its Minecraft class. */
public final class PhysicalStateAccess {
    private PhysicalStateAccess() {}

    public interface MotionAnimation { void captureMotionAnimation(PhysicalState.Builder state); }
    public interface Input {
        void restorePhysicalInput(PhysicalInput value);
    }
    public interface Base {
        void captureBasePhysics(PhysicalState.Builder state);
        void captureRelationships(PhysicalState.Builder state);
    }
    public interface Age { void captureAgePhysics(PhysicalState.Builder state); }
    public interface Living { void captureLivingPhysics(PhysicalState.Builder state); }
    public interface Player {
        void capturePlayerPhysics(PhysicalState.Builder state);
        void replayPlayerTick();
        void replayPlayerAiStep();
    }
    public interface Local { void captureLocalPhysics(PhysicalState.Builder state); }
    public interface Boat {
        void captureBoatPhysics(PhysicalState.Builder state);
        float angularVelocity();
        void correctAngularVelocity(float value);
    }
    public interface Horse { void captureHorsePhysics(PhysicalState.Builder state); }
    public interface FluidTracker {
        FluidPhysicsState.Tracker captureFluidTracker();
        void restoreFluidTracker(FluidPhysicsState.Tracker state);
    }
    public interface FluidAccumulator {
        void setNativeStrength(float strength);
        FluidPhysicsState.Current captureFluidCurrent();
        void restoreFluidCurrent(FluidPhysicsState.Current state);
    }
    public interface Fluid { void captureFluidPhysics(PhysicalState.Builder state); }
}
