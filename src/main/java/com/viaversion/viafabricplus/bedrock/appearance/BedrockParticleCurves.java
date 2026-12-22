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

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import net.pistonmaster.cubeconverter.particle.ParticleCurves;

import java.io.IOException;

record BedrockParticleCurves(ParticleCurves<BedrockMolang> curves) {
    // Limit untrusted pack work before copying expressions into the shaded JSON tree.
    private static final int MAX_CURVES = 128;
    private static final int MAX_NODES = 256;

    static BedrockParticleCurves read(final JsonElement value) throws IOException {
        if (value != null && value.isJsonObject()) {
            final var curves = value.getAsJsonObject();
            if (curves.size() > MAX_CURVES) throw new IOException("Too many particle curves");
            for (final var entry : curves.entrySet()) {
                if (!entry.getValue().isJsonObject()) throw new IOException("Invalid particle curve");
                final var nodes = entry.getValue().getAsJsonObject().get("nodes");
                if (nodes != null && (nodes.isJsonArray() && nodes.getAsJsonArray().size() > MAX_NODES
                        || nodes.isJsonObject() && nodes.getAsJsonObject().size() > MAX_NODES))
                    throw new IOException("Too many particle curve nodes");
            }
        }
        return new BedrockParticleCurves(ParticleCurves.<BedrockMolang>read(
                value == null ? null : GsonTrees.toViaVersion(value),
                (source, fallback) -> {
                    final var program = BedrockMolang.Program.parse(new JsonPrimitive(source), fallback);
                    return environment -> environment.evaluate(program, fallback);
                },
                name -> {
                    final var handle = BedrockMolang.variableHandle(name);
                    return (environment, result) -> environment.variable(handle, result);
                }));
    }

    void apply(final BedrockMolang environment) {
        this.curves.apply(environment);
    }
}
