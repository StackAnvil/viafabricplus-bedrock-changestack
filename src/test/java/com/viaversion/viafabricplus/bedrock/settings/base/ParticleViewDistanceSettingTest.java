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

package com.viaversion.viafabricplus.bedrock.settings.base;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParticleViewDistanceSettingTest {
    @Test
    void persistsContinuousValuesWithoutRounding() {
        final var setting = new ParticleViewDistanceSetting();
        setting.set(0.37251F);
        final var json = new JsonObject();
        setting.write(json);
        final var loaded = new ParticleViewDistanceSetting();
        loaded.read(json);
        assertEquals(0.37251F, loaded.value());
        loaded.set(2F);
        loaded.write(json);
        setting.read(json);
        assertEquals(1F, setting.value());
        loaded.set(-1F);
        loaded.write(json);
        setting.read(json);
        assertEquals(0F, setting.value());
    }

    @Test
    void retainsStateWhenSavedDataIsMissingOrHasAnInvalidType() {
        final var setting = new ParticleViewDistanceSetting();
        setting.set(0.5F);
        final var json = new JsonObject();
        setting.write(json);
        final String key = json.keySet().iterator().next();
        for (final var invalid : new JsonElement[]{JsonNull.INSTANCE, new JsonObject(), new JsonArray(), new JsonPrimitive(true)}) {
            json.add(key, invalid);
            setting.read(json);
            assertEquals(0.5F, setting.value());
        }
        setting.read(new JsonObject());
        assertEquals(0.5F, setting.value());
    }
}
