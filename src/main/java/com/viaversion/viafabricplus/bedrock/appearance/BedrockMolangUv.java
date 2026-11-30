/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import org.redlance.mocha.runtime.value.ObjectProperty;
import org.redlance.mocha.runtime.value.ObjectValue;
import org.redlance.mocha.runtime.value.Value;

import java.util.Locale;
import java.util.Map;

/** A Molang struct with u and v members, like the native surface particle texture coordinate and size. */
public record BedrockMolangUv(float u, float v) implements ObjectValue {
    public static final BedrockMolangUv ZERO = new BedrockMolangUv(0, 0);

    @Override
    public ObjectProperty getProperty(final String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "u" -> ObjectProperty.property(Value.of(this.u), true);
            case "v" -> ObjectProperty.property(Value.of(this.v), true);
            default -> null;
        };
    }

    @Override
    public Map<String, ObjectProperty> entries() {
        return Map.of("u", this.getProperty("u"), "v", this.getProperty("v"));
    }
}
