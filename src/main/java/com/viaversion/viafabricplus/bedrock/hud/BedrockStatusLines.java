/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiViewport;
import com.viaversion.viafabricplus.injection.access.core.IConnection;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.raphimc.viabedrock.api.model.HudStatusLines;
import net.raphimc.viabedrock.protocol.storage.GameRulesStorage;

/**
 * Draws the native HUD's player_position and number_of_days_played controls. In hud_screen.json they are the first
 * drawn rows of root_panel/chat_stack, a vertical stack at the top left of the screen. Each is a black image of its
 * label size plus 6 x 2 units with a white, shadowed label anchored to its bottom middle.
 */
public final class BedrockStatusLines {

    /** The image's authored 0.7 alpha is replaced by #hud_text_background_alpha, the 0.6 default text background opacity. */
    static final float BACKGROUND_OPACITY = .6F;
    static final int PADDING_X = 6;
    static final int PADDING_Y = 2;

    private BedrockStatusLines() {
    }

    public static void draw(final GuiGraphicsExtractor graphics) {
        final var client = Minecraft.getInstance();
        final var player = client.player;
        if (player == null || client.getConnection() == null
                || !(client.getConnection().getConnection() instanceof IConnection connection)) return;
        final var user = connection.viaFabricPlus$getUserConnection();
        if (user == null || !user.has(GameRulesStorage.class)) return;
        final var lines = HudStatusLines.current(user, player.getX(), player.getY(), player.getZ());
        final List<String> texts = new ArrayList<>(2);
        lines.position().ifPresent(texts::add);
        lines.daysPlayed().ifPresent(texts::add);
        if (texts.isEmpty()) return;
        final var font = client.font;
        final var boxes = layout(texts.stream().map(font::width).toList(), font.lineHeight);
        final int background = Math.round(BACKGROUND_OPACITY * 255F) << 24;
        final var viewport = NativeUiViewport.current();
        graphics.pose().pushMatrix();
        try {
            graphics.pose().scale(viewport.renderScale(), viewport.renderScale());
            for (int i = 0; i < boxes.size(); i++) {
                final Box box = boxes.get(i);
                graphics.fill(box.left(), box.top(), box.right(), box.bottom(), background);
                graphics.text(font, Component.literal(texts.get(i)), box.left() + PADDING_X / 2, box.bottom() - font.lineHeight, -1, true);
            }
        } finally {
            graphics.pose().popMatrix();
        }
    }

    /** Stacks one box per label from the top left, in native UI units. */
    static List<Box> layout(final List<Integer> textWidths, final int lineHeight) {
        final List<Box> boxes = new ArrayList<>(textWidths.size());
        int top = 0;
        for (final int width : textWidths) {
            final int bottom = top + lineHeight + PADDING_Y;
            boxes.add(new Box(0, top, width + PADDING_X, bottom));
            top = bottom;
        }
        return List.copyOf(boxes);
    }

    record Box(int left, int top, int right, int bottom) {
    }
}
