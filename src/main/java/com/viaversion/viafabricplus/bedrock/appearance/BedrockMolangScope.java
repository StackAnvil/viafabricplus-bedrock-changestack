/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.redlance.mocha.runtime.Scope;
import org.redlance.mocha.runtime.value.ObjectProperty;
import org.redlance.mocha.runtime.value.Value;

/**
 * A case-insensitive Molang scope that stores names in lowercase. Mocha's scope folds the case of every name it
 * reads, and actor scripts read their bindings many times per frame. Pack scripts almost always spell names in
 * lowercase, so a lookup tries the name as written before folding it.
 */
final class BedrockMolangScope implements Scope {
    private final Map<String, ObjectProperty> bindings;
    private boolean readOnly;

    BedrockMolangScope(final Scope source) {
        this(new HashMap<>());
        source.entries().forEach((name, property) -> this.bindings.put(name.toLowerCase(Locale.ROOT), property));
    }

    private BedrockMolangScope(final Map<String, ObjectProperty> bindings) {
        this.bindings = bindings;
    }

    @Override
    public ObjectProperty getProperty(final String name) {
        final ObjectProperty exact = this.bindings.get(name);
        return exact != null ? exact : this.bindings.get(name.toLowerCase(Locale.ROOT));
    }

    @Override
    public boolean set(final String name, final Value value) {
        if (this.readOnly) return false;
        final String key = name.toLowerCase(Locale.ROOT);
        if (value == null) this.bindings.remove(key);
        else this.bindings.put(key, ObjectProperty.property(value, false));
        return true;
    }

    @Override
    public Scope copy() {
        return new BedrockMolangScope(new HashMap<>(this.bindings));
    }

    @Override
    public void readOnly(final boolean readOnly) {
        this.readOnly = readOnly;
    }

    @Override
    public boolean readOnly() {
        return this.readOnly;
    }

    @Override
    public Map<String, ObjectProperty> entries() {
        return this.bindings;
    }
}
