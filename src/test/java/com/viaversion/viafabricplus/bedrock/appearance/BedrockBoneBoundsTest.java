/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.runtime.value.MutableObjectBinding;
import org.redlance.mocha.runtime.value.ObjectProperty;
import org.redlance.mocha.runtime.value.Value;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockBoneBoundsTest {
    @Test
    void readsRestPoseCubeBoundsByLowercaseBoneNameAndAppliesInflate() {
        final var bounds = BedrockBoneBounds.read(JsonParser.parseString("""
            {"bones":[
              {"name":"Leg1A","cubes":[{"origin":[1,0,7],"size":[4,11,4],"inflate":0.5}]},
              {"name":"Empty"},
              {"name":"Head","cubes":[{"origin":[-2,16,-11],"size":[4,12,7],"inflate":[1,0,0]}]}
            ]}
            """).getAsJsonObject());
        assertEquals(2, bounds.size());
        assertNull(bounds.get("empty"));
        final var leg = bounds.get("leg1a");
        assertEquals(0.5F, component(leg, "min", "x"));
        assertEquals(-0.5F, component(leg, "min", "y"));
        assertEquals(6.5F, component(leg, "min", "z"));
        assertEquals(5.5F, component(leg, "max", "x"));
        assertEquals(11.5F, component(leg, "max", "y"));
        assertEquals(11.5F, component(leg, "max", "z"));
        assertEquals(-3F, component(bounds.get("head"), "min", "x"));
        assertEquals(16F, component(bounds.get("head"), "min", "y"));
        assertEquals(3F, component(bounds.get("head"), "max", "x"));
        assertEquals(28F, component(bounds.get("head"), "max", "y"));
    }

    @Test
    void ignoresMalformedGeometryInsteadOfFailingTheActor() {
        assertTrue(BedrockBoneBounds.read(JsonParser.parseString("{}").getAsJsonObject()).isEmpty());
        assertTrue(BedrockBoneBounds.read(JsonParser.parseString("""
            {"bones":[{"name":"bad","cubes":[{"origin":[0,1],"size":[1,2,3]}]}]}
            """).getAsJsonObject()).isEmpty());
    }

    private static float component(final MutableObjectBinding bounds, final String vector, final String axis) {
        final ObjectProperty property = bounds.getProperty(vector);
        assertNotNull(property);
        final ObjectProperty component = ((MutableObjectBinding) property.value()).getProperty(axis);
        assertNotNull(component);
        return ((Value) component.value()).getAsNumber();
    }
}
