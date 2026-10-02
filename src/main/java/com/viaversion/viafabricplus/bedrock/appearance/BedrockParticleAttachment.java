/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.Map;

/** An actor and its optional world locator sampled together for an emitter update. */
public final class BedrockParticleAttachment {
    private final Matrix rotating, fixed, locator;
    private final AABB bounds;
    private final Map<String, Object> queries;
    private final Vec3 offset;

    public BedrockParticleAttachment(final Vec3 position, final float yaw, final Matrix4fc locator, final AABB bounds,
                                    final Map<String, Object> queries) {
        this.rotating = Matrix.actor(position, yaw);
        this.fixed = Matrix.actor(position, 0);
        this.locator = locator == null ? null : new Matrix(locator.get(new float[16]));
        this.bounds = bounds;
        this.queries = Map.copyOf(queries);
        this.offset = Vec3.ZERO;
    }

    private BedrockParticleAttachment(final BedrockParticleAttachment attachment, final Vec3 offset) {
        this.rotating = attachment.rotating;
        this.fixed = attachment.fixed;
        this.locator = attachment.locator;
        this.bounds = attachment.bounds;
        this.queries = attachment.queries;
        this.offset = offset;
    }

    /** Replaces the native binding offset; a resolved locator ignores it. */
    BedrockParticleAttachment withOffset(final Vec3 offset) {
        return new BedrockParticleAttachment(this, offset);
    }

    AABB bounds() { return this.bounds; }
    Map<String, Object> queries() { return this.queries; }
    boolean hasLocator(final boolean position) { return position && this.locator != null; }

    Matrix matrix(final boolean position, final boolean rotation) {
        // The native locator branch retains all axes regardless of the rotation flag.
        if (this.hasLocator(position)) return this.locator;
        final Matrix actor = rotation ? this.rotating : this.fixed;
        return position ? actor.offset(this.offset) : actor.withoutTranslation();
    }

    /** Column-major float products retain the target's scalar operation order. */
    static final class Matrix {
        static final Matrix IDENTITY = translation(Vec3.ZERO);
        private final float[] values;

        Matrix(final float[] values) {
            if (values.length != 16) throw new IllegalArgumentException("Invalid particle matrix");
            for (final float value : values)
                if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite particle matrix");
            this.values = values.clone();
        }

        static Matrix translation(final Vec3 position) {
            return new Matrix(new float[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0,
                    (float) position.x, (float) position.y, (float) position.z, 1});
        }

        Matrix offset(final Vec3 offset) {
            final float[] translated = this.values.clone();
            translated[12] += (float) offset.x;
            translated[13] += (float) offset.y;
            translated[14] += (float) offset.z;
            return new Matrix(translated);
        }

        static Matrix actor(final Vec3 position, final float yaw) {
            float angle = ((180F - yaw) + 180F) % 360F;
            if (angle < 0) angle += 360F;
            angle = (angle - 180F) * 0.017453292F;
            final float cosine = (float) Math.cos(angle), sine = (float) Math.sin(angle);
            return new Matrix(new float[] {cosine, 0, 0F - sine, 0, 0, (1F - cosine) + cosine, 0, 0,
                    sine, 0, cosine, 0, (float) position.x, (float) position.y, (float) position.z, 1});
        }

        Vec3 origin() { return new Vec3(this.values[12], this.values[13], this.values[14]); }

        Matrix withoutTranslation() {
            final float[] copy = this.values.clone();
            copy[12] = copy[13] = copy[14] = 0;
            return new Matrix(copy);
        }

        Matrix multiply(final Matrix right) {
            final float[] result = new float[16];
            for (int column = 0; column < 4; column++) for (int row = 0; row < 4; row++) {
                final int offset = column * 4;
                result[offset + row] = ((this.values[row] * right.values[offset]
                        + this.values[4 + row] * right.values[offset + 1])
                        + this.values[8 + row] * right.values[offset + 2])
                        + this.values[12 + row] * right.values[offset + 3];
            }
            return new Matrix(result);
        }

        Vector3f position(final Vector3f value) {
            final float x = value.x, y = value.y, z = value.z;
            return value.set((this.values[8] * z + this.values[12]) + (this.values[4] * y + this.values[0] * x),
                    (this.values[9] * z + this.values[13]) + (this.values[5] * y + this.values[1] * x),
                    (this.values[10] * z + this.values[14]) + (this.values[6] * y + this.values[2] * x));
        }

        Vector3f direction(final Vector3f value) {
            final float x = value.x, y = value.y, z = value.z;
            return value.set(this.values[8] * z + (this.values[4] * y + this.values[0] * x),
                    this.values[9] * z + (this.values[5] * y + this.values[1] * x),
                    this.values[10] * z + (this.values[6] * y + this.values[2] * x));
        }

        float[] values() { return this.values.clone(); }
    }
}
