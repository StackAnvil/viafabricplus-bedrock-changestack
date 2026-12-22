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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import net.pistonmaster.cubeconverter.particle.ParticleComponents;

import java.io.IOException;

/** Native emitter activation, cycle scheduling, and permanent expiration. */
record BedrockParticleLifetime(Kind kind, BedrockMolang.Program activeTime, BedrockMolang.Program sleepTime,
                               BedrockMolang.Program activation, BedrockMolang.Program expiration) {
    enum Kind { ONCE, LOOPING, DEFAULT }

    static BedrockParticleLifetime read(final ParticleComponents components) throws IOException {
        final ParticleComponents.EmitterLifetime lifetime;
        try {
            lifetime = components.emitterLifetime();
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid particle lifetime", invalid);
        }
        return new BedrockParticleLifetime(Kind.valueOf(lifetime.kind().name()),
                BedrockMolang.Program.parse(GsonTrees.toMinecraft(lifetime.activeTime()), 0),
                BedrockMolang.Program.parse(GsonTrees.toMinecraft(lifetime.sleepTime()), 0),
                !lifetime.hasExpression() ? null : BedrockMolang.Program.parse(GsonTrees.toMinecraft(lifetime.activation()), 1),
                !lifetime.hasExpression() ? null : BedrockMolang.Program.parse(GsonTrees.toMinecraft(lifetime.expiration()), 0));
    }

    Clock clock(final BedrockMolang environment) { return new Clock(environment); }

    final class Clock {
        private long age, active = duration(1_000_000F), sleep;
        private boolean firstUpdate = true, expired, hadActor;

        private Clock(final BedrockMolang environment) {
            environment.variable(BedrockMolang.EMITTER_AGE, 0);
            this.configure(environment);
        }

        private void configure(final BedrockMolang environment) {
            if (kind == Kind.ONCE || kind == Kind.LOOPING) {
                this.active = duration(environment.evaluate(activeTime, 0));
                this.sleep = kind == Kind.LOOPING ? duration(environment.evaluate(sleepTime, 0)) : 0;
            }
        }

        boolean expired() { return this.expired; }

        Frame advance(final long nanos, final boolean actor, final boolean contextValid, final BedrockMolang environment,
                      final Runnable update, final Runnable restart, final Runnable expirationEvent) {
            // The frame scheduler caps each incoming delta before accumulating scheduled updates.
            final long elapsed = nanos;
            final long previous = this.age;
            final boolean first = this.firstUpdate;
            this.age += elapsed;
            final float age = (float) this.age / 1_000_000_000F;
            final float lifetime = (float) this.active / 1_000_000_000F;
            environment.variable(BedrockMolang.EMITTER_AGE, age);
            environment.variable(BedrockMolang.EMITTER_LIFETIME, lifetime);
            environment.clock(age, age, (float) elapsed / 1_000_000_000F);
            if (!contextValid || this.hadActor && !actor) this.expire(expirationEvent);
            this.hadActor |= actor;
            final boolean activated = (activation == null || environment.evaluate(activation, 1) != 0)
                    && (this.age <= this.active || this.firstUpdate);
            update.run();
            if (!this.expired) {
                if (this.age >= this.active + this.sleep) {
                    this.configure(environment);
                    if (!actor || kind != Kind.LOOPING && activation == null) this.expire(expirationEvent);
                    restart.run();
                    // Native resets once per update, keeps particles, and discards overshoot.
                    this.age = 0;
                }
                if (!this.expired && expiration != null && environment.evaluate(expiration, 0) != 0)
                    this.expire(expirationEvent);
            }
            final boolean emitting = activated && (!this.expired || this.firstUpdate);
            this.firstUpdate = false;
            // Molang context retains the age and duration sampled before a cycle restart.
            return new Frame(elapsed, age, lifetime, emitting, previous, this.age, first);
        }

        void expire(final Runnable event) {
            if (this.expired) return;
            event.run();
            this.expired = true;
        }
    }

    static long duration(final float seconds) {
        final float nanos = seconds * 1_000_000_000F;
        // cvttss2si returns the signed minimum for an out-of-range conversion.
        return !Float.isFinite(nanos) || nanos >= 0x1p63F || nanos < -0x1p63F ? Long.MIN_VALUE : (long) nanos;
    }

    record Frame(long nanos, float age, float lifetime, boolean emitting, long previous, long current, boolean first) {}
}
