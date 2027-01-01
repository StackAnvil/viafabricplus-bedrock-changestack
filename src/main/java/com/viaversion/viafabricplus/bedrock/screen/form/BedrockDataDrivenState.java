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

package com.viaversion.viafabricplus.bedrock.screen.form;

import net.pistonmaster.stackanvil.forms.FieldEdits;

import net.raphimc.viabedrock.api.model.DataDrivenScreenMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.DataDrivenScreenUi;

/**
 * The shown data-driven form plus local edits that the backend has not acknowledged yet. Native OreUI writes each edit
 * into the client data store at once, so a server update to other paths never discards typing. ViaBedrock owns that
 * store here, so the frontend keeps an edit until a form arrives that was evaluated after it.
 */
final class BedrockDataDrivenState {
    private final FieldEdits<DataDrivenScreenUi.Binding, DataDrivenScreenUi.Form> state;

    BedrockDataDrivenState(final DataDrivenScreenMessage message) {
        this.state = new FieldEdits<>(message.screen(), message.form(), message.acknowledged());
    }

    int screen() { return this.state.screen(); }

    DataDrivenScreenUi.Form form() { return this.state.form(); }

    boolean update(final DataDrivenScreenMessage message) {
        return this.state.update(message.screen(), message.form(), message.acknowledged());
    }

    long edit(final DataDrivenScreenUi.Binding binding, final Object value) {
        return this.state.edit(binding, value);
    }

    DataDrivenScreenUi.Option selectedOption(final DataDrivenScreenUi.Dropdown dropdown) {
        final double value = this.value(dropdown.binding(), dropdown.value()) instanceof Number number ? number.doubleValue() : dropdown.value();
        for (final var option : dropdown.options()) {
            if (option.value() == value) return option;
        }
        return null;
    }

    Object value(final DataDrivenScreenUi.Binding binding, final Object evaluated) {
        return this.state.value(binding, evaluated);
    }
}
