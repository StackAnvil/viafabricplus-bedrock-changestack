/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import java.util.List;
import net.raphimc.viabedrock.api.model.DataDrivenScreenMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.DataDrivenScreenUi;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class BedrockDataDrivenStateTest {
    private static final DataDrivenScreenUi.Binding NAME = new DataDrivenScreenUi.Binding("minecraft", "form", "layout[0].text");

    private static DataDrivenScreenMessage message(final long acknowledged, final String name, final String title) {
        return new DataDrivenScreenMessage(4, acknowledged, new DataDrivenScreenUi.Form(title,
            List.of(new DataDrivenScreenUi.TextField("Name", "", NAME, name, false)), null));
    }

    @Test
    void aServerUpdateKeepsTypingUntilItAcknowledgesThatEdit() {
        final var state = new BedrockDataDrivenState(message(0, "", "Old"));
        state.edit(NAME, "a");
        final long second = state.edit(NAME, "ab");

        // The server retitles the form after the first keystroke reached it.
        assertEquals(true, state.update(message(1, "a", "New")));
        assertEquals("New", state.form().title());
        assertEquals("ab", state.value(NAME, "a"));

        // Once the backend has applied the second keystroke, its evaluated value is shown again.
        state.update(message(second, "ab", "New"));
        assertEquals("ab", state.value(NAME, "ab"));
        // A later server overwrite of the same path wins, as in the native data store.
        state.update(message(second, "server", "New"));
        assertEquals("server", state.value(NAME, "server"));
    }

    @Test
    void reorderedOrForeignMessagesDoNotReplaceTheForm() {
        final var state = new BedrockDataDrivenState(message(3, "", "Current"));
        assertFalse(state.update(message(2, "", "Stale")));
        assertFalse(state.update(new DataDrivenScreenMessage(5, 4, message(4, "", "Other").form())));
        assertEquals("Current", state.form().title());
        assertEquals(4, state.edit(NAME, "x"));
    }
}
