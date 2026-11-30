/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import java.util.HashMap;
import java.util.Map;
import net.raphimc.viabedrock.api.model.DataDrivenScreenMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.DataDrivenScreenUi;

/**
 * The shown data-driven form plus local edits that the backend has not acknowledged yet. Native OreUI writes each edit
 * into the client data store at once, so a server update to other paths never discards typing. ViaBedrock owns that
 * store here, so the frontend keeps an edit until a form arrives that was evaluated after it.
 */
final class BedrockDataDrivenState {
    private final int screen;
    private final Map<DataDrivenScreenUi.Binding, Local> local = new HashMap<>();
    private DataDrivenScreenUi.Form form;
    private long acknowledged;
    private long edits;

    BedrockDataDrivenState(final DataDrivenScreenMessage message) {
        this.screen = message.screen();
        this.form = message.form();
        this.acknowledged = message.acknowledged();
        this.edits = message.acknowledged();
    }

    int screen() { return this.screen; }

    DataDrivenScreenUi.Form form() { return this.form; }

    /** Applies a newer evaluation of the same screen. Older or reordered messages are ignored. */
    boolean update(final DataDrivenScreenMessage message) {
        if (message.screen() != this.screen || message.form() == null || message.acknowledged() < this.acknowledged) return false;
        this.form = message.form();
        this.acknowledged = message.acknowledged();
        this.local.values().removeIf(edit -> edit.number <= message.acknowledged());
        return true;
    }

    /** Records a local edit and returns its number for the backend. */
    long edit(final DataDrivenScreenUi.Binding binding, final Object value) {
        final long number = ++this.edits;
        if (value != null) this.local.put(binding, new Local(value, number));
        return number;
    }

    /** The value to show: an unacknowledged local edit, else the evaluated form value. */
    Object value(final DataDrivenScreenUi.Binding binding, final Object evaluated) {
        final Local edit = binding == null ? null : this.local.get(binding);
        return edit == null ? evaluated : edit.value;
    }

    private record Local(Object value, long number) {}
}
