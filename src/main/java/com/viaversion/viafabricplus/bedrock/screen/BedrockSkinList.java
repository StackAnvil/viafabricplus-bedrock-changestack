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

package com.viaversion.viafabricplus.bedrock.screen;

import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** A two-line list of skins. Selecting a row previews it, and a double click runs the screen's main action. */
final class BedrockSkinList extends ObjectSelectionList<BedrockSkinList.Row> {
    private static final int ROW_HEIGHT = 26;

    record Entry(Component name, Component detail) {
    }

    private final IntConsumer selected;
    private final IntConsumer activated;

    BedrockSkinList(final Minecraft minecraft, final int x, final int y, final int width, final int height,
                    final IntConsumer selected, final IntConsumer activated) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.setX(x);
        this.selected = selected;
        this.activated = activated;
    }

    void show(final List<Entry> entries, final int selection) {
        this.clearEntries();
        for (int index = 0; index < entries.size(); index++) this.addEntry(new Row(index, entries.get(index)));
        if (selection >= 0 && selection < entries.size()) {
            super.setSelected(this.children().get(selection));
            this.scrollToEntry(this.children().get(selection));
        }
    }

    @Override
    public int getRowWidth() {
        return this.getWidth() - 12;
    }

    @Override
    public void setSelected(final @Nullable Row row) {
        final boolean changed = row != this.getSelected();
        super.setSelected(row);
        if (row != null && changed) this.selected.accept(row.index);
    }

    final class Row extends ObjectSelectionList.Entry<Row> {
        private final int index;
        private final BedrockSkinList.Entry entry;

        private Row(final int index, final BedrockSkinList.Entry entry) {
            this.index = index;
            this.entry = entry;
        }

        @Override
        public void extractContent(final GuiGraphicsExtractor graphics, final boolean hovered) {
            final var font = BedrockSkinList.this.minecraft.font;
            final int left = BedrockSkinList.this.getRowLeft() + 4;
            final int width = BedrockSkinList.this.getRowWidth() - 8;
            graphics.text(font, BedrockScreenLayout.ellipsize(font, this.entry.name(), width), left, this.getY() + 3, -1);
            graphics.text(font, BedrockScreenLayout.ellipsize(font, this.entry.detail(), width), left, this.getY() + 14,
                BedrockScreenLayout.MUTED);
        }

        @Override
        public boolean mouseClicked(final MouseButtonEvent click, final boolean doubled) {
            BedrockSkinList.this.setSelected(this);
            if (doubled) BedrockSkinList.this.activated.accept(this.index);
            return true;
        }

        @Override
        public Component getNarration() {
            return Component.translatable("narrator.select", this.entry.name());
        }
    }
}
