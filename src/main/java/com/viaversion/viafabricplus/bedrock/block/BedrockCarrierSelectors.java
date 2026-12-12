/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import com.google.common.base.Splitter;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Finds the states that a block state variant selector names through an index of property values. Java tests each
 * selector against every state, and a carrier block's definition has one selector per slot: 4,096 selectors over
 * 8,192 states for each carrier, which held one reload worker for about half a second of every server join. The
 * index visits the same states in the same order and parses selectors like {@code VariantSelector}.
 */
public final class BedrockCarrierSelectors {
    private static final Splitter COMMA_SPLITTER = Splitter.on(',');
    private static final Splitter EQUAL_SPLITTER = Splitter.on('=').limit(2);

    private final StateDefinition<Block, BlockState> definition;
    private final List<BlockState> states;
    private final Map<Property<?>, Map<Comparable<?>, BitSet>> statesByValue = new HashMap<>();

    public BedrockCarrierSelectors(final StateDefinition<Block, BlockState> definition) {
        this.definition = definition;
        this.states = definition.getPossibleStates();
        for (final Property<?> property : definition.getProperties()) {
            final Map<Comparable<?>, BitSet> byValue = new HashMap<>();
            for (int index = 0; index < this.states.size(); index++) {
                byValue.computeIfAbsent(this.states.get(index).getValue(property), value -> new BitSet(this.states.size())).set(index);
            }
            this.statesByValue.put(property, byValue);
        }
    }

    /** Passes each state that the selector matches to the action, in the definition's state order. */
    public void forEachMatch(final String selector, final Consumer<BlockState> action) {
        final BitSet matches = new BitSet(this.states.size());
        matches.set(0, this.states.size());
        for (final Map.Entry<Property<?>, Comparable<?>> entry : this.parse(selector).entrySet()) {
            final BitSet withValue = this.statesByValue.get(entry.getKey()).get(entry.getValue());
            if (withValue == null) {
                return;
            }
            matches.and(withValue);
        }
        for (int index = matches.nextSetBit(0); index >= 0; index = matches.nextSetBit(index + 1)) {
            action.accept(this.states.get(index));
        }
    }

    private Map<Property<?>, Comparable<?>> parse(final String selector) {
        final Map<Property<?>, Comparable<?>> values = new HashMap<>();
        for (final String keyValue : COMMA_SPLITTER.split(selector)) {
            final Iterator<String> parts = EQUAL_SPLITTER.split(keyValue).iterator();
            if (!parts.hasNext()) {
                continue;
            }
            final String name = parts.next();
            final Property<?> property = this.definition.getProperty(name);
            if (property != null && parts.hasNext()) {
                final String text = parts.next();
                final Comparable<?> value = property.getValue(text).orElse(null);
                if (value == null) {
                    throw new RuntimeException("Unknown value: '" + text + "' for blockstate property: '" + name + "' " + property.getPossibleValues());
                }
                values.put(property, value);
            } else if (!name.isEmpty()) {
                throw new RuntimeException("Unknown blockstate property: '" + name + "'");
            }
        }
        return values;
    }
}
