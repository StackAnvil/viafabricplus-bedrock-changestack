/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.hud;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockRenderingMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;

import java.util.Comparator;

public final class BedrockScoreboardRenderer {
    private BedrockScoreboardRenderer() {
    }

    public static boolean render(final Minecraft minecraft, final GuiGraphicsExtractor graphics, final Font font,
                                 final Objective objective, final Comparator<PlayerScoreEntry> order) {
        if (!BedrockRenderingMetadata.active()) return false;
        final var image = BedrockScoreboardImages.image(objective.getDisplayName());
        if (image == null) return false;
        final var scoreboard = objective.getScoreboard();
        final var format = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        final var entries = scoreboard.listPlayerScores(objective).stream().filter(entry -> !entry.isHidden()).sorted(order).limit(15)
            .map(entry -> new Entry(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName()), entry.formatValue(format)))
            .toList();
        int width = image.width() + Math.abs(image.offsetX()) * 2;
        final int separator = font.width(": ");
        for (final var entry : entries) {
            final int scoreWidth = font.width(entry.score);
            width = Math.max(width, font.width(entry.name) + (scoreWidth == 0 ? 0 : separator + scoreWidth));
        }
        final Layout layout = layout(graphics.guiWidth(), graphics.guiHeight(), width, entries.size(), image);
        graphics.fill(layout.left - 2, layout.headerTop - 1, layout.right, layout.rowTop - 1, minecraft.options.getBackgroundColor(.4F));
        graphics.fill(layout.left - 2, layout.rowTop - 1, layout.right, layout.bottom, minecraft.options.getBackgroundColor(.3F));
        graphics.blit(image.texture(), layout.imageX, layout.imageY, layout.imageX + image.width(), layout.imageY + image.height(), 0, 1, 0, 1);
        for (int i = 0; i < entries.size(); i++) {
            final var entry = entries.get(i);
            final int y = layout.rowTop + i * image.rowHeight();
            graphics.text(font, entry.name, layout.left, y, -1, false);
            graphics.text(font, entry.score, layout.right - font.width(entry.score), y, -1, false);
        }
        return true;
    }

    static Layout layout(final int guiWidth, final int guiHeight, final int width, final int rows, final BedrockScoreboardImages.Image image) {
        final int headerHeight = Math.max(9, image.height() + image.offsetY()) - Math.min(0, image.offsetY());
        final int headerTop = (guiHeight - headerHeight - rows * image.rowHeight()) / 2;
        final int rowTop = headerTop + headerHeight;
        final int bottom = rowTop + rows * image.rowHeight();
        final int origin = headerTop - Math.min(0, image.offsetY());
        final int left = guiWidth - width - 3;
        return new Layout(left, guiWidth - 1, headerTop, rowTop, bottom,
            left + (width - image.width()) / 2 + image.offsetX(), origin + image.offsetY());
    }

    private record Entry(Component name, Component score) {
    }

    record Layout(int left, int right, int headerTop, int rowTop, int bottom, int imageX, int imageY) {
    }
}
