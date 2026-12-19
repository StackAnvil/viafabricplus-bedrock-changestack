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

import com.google.gson.JsonObject;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;

/** Remember the decision separately so loading a profile never reapplies a preset over manual changes. */
public final class FeelPresetAction extends ActionSetting {
    private static final String CHOSEN = "feel_preset_chosen";
    private boolean chosen;

    public FeelPresetAction(final Supplier<Component> value, final Runnable next) {
        super(Component.translatable("bedrock_settings.viafabricplus.feel_preset"), value, next);
    }

    public boolean needsChoice(final ProtocolVersion resolvedVersion) {
        return !this.chosen && BedrockProtocolVersion.BEDROCK_LATEST.equals(resolvedVersion);
    }

    public void choose(final FeelPreset preset, final List<FeelPreset.Choice> choices) {
        preset.apply(choices);
        this.chosen = true;
    }

    @Override
    public void run() {
        super.run();
        this.chosen = true;
    }

    @Override
    public void write(final JsonObject object) {
        object.addProperty(CHOSEN, this.chosen);
    }

    @Override
    public void read(final JsonObject object) {
        final var value = object.get(CHOSEN);
        this.chosen = value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
    }
}
