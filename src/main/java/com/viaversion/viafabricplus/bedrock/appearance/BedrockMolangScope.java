/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.raphimc.viabedrock.api.util.MoLangEngine;
import org.redlance.mocha.runtime.Scope;
import org.redlance.mocha.runtime.value.ObjectProperty;
import org.redlance.mocha.runtime.value.Value;

/**
 * A case-insensitive Molang scope that stores names in lowercase. Mocha's scope folds the case of every name it
 * reads, and actor scripts read their bindings many times per frame. Pack scripts almost always spell names in
 * lowercase, so a lookup tries the name as written before folding it.
 */
final class BedrockMolangScope implements MoLangEngine.RevisionedScope {
    private final Map<String, ObjectProperty> bindings;
    // Scripts read their bindings through the same parsed name instances, so found names skip hashing.
    private final Map<String, ObjectProperty> byInstance = new IdentityHashMap<>();
    private boolean readOnly;
    private long revision;

    BedrockMolangScope(final Scope source) {
        this(new HashMap<>());
        source.entries().forEach((name, property) -> this.bindings.put(name.toLowerCase(Locale.ROOT), property));
    }

    private BedrockMolangScope(final Map<String, ObjectProperty> bindings) {
        this.bindings = bindings;
    }

    @Override
    public ObjectProperty getProperty(final String name) {
        ObjectProperty property = this.byInstance.get(name);
        if (property != null) return property;
        property = this.bindings.get(name);
        if (property == null) property = this.bindings.get(name.toLowerCase(Locale.ROOT));
        if (property != null) {
            if (this.byInstance.size() >= 256) this.byInstance.clear();
            this.byInstance.put(name, property);
        }
        return property;
    }

    @Override
    public boolean set(final String name, final Value value) {
        if (this.readOnly) return false;
        final String key = name.toLowerCase(Locale.ROOT);
        final ObjectProperty existing = this.bindings.get(key);
        // Frames rebind the same cached binding objects, which must not discard the resolved names.
        if (existing != null && value != null && existing.value() == value) return true;
        if (value == null) this.bindings.remove(key);
        else this.bindings.put(key, ObjectProperty.property(value, false));
        this.byInstance.clear();
        this.revision++;
        return true;
    }

    @Override
    public long revision() {
        return this.revision;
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
