/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

final class NativeUiTextTest {
    @Test
    void tooltipParagraphsPreserveStyledRunsAndNormalizeCrossRunCrLf() {
        final var text = Component.literal("\r\nCat\r").withStyle(ChatFormatting.RED)
            .append(Component.literal("\nBackswag\n").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
            .append(Component.literal("Press to purchase\n\n").withStyle(ChatFormatting.BLUE));
        final var font = font();
        final var unwrapped = NativeUiText.tooltipLines(font, text, Integer.MAX_VALUE);
        assertEquals(List.of("", "Cat", "Backswag", "Press to purchase", "", ""), unwrapped.stream().map(NativeUiTextTest::plain).toList());
        final List<Style> styles = new ArrayList<>();
        unwrapped.get(2).accept((index, style, codePoint) -> { styles.add(style); return true; });
        assertTrue(styles.stream().allMatch(style -> style.isBold() && style.getColor().equals(Style.EMPTY.withColor(ChatFormatting.GREEN).getColor())));
        final var wrapped = NativeUiText.tooltipLines(font, text, 5);
        assertTrue(wrapped.size() > unwrapped.size());
        assertTrue(wrapped.stream().allMatch(line -> plain(line).length() <= 5));
        assertEquals("CatBackswagPresstopurchase", wrapped.stream().map(NativeUiTextTest::plain).reduce("", String::concat).replace(" ", ""));
        assertEquals(1, NativeUiText.paragraphs(Component.literal("literal\\ntext")).size());
    }

    private static Font font() {
        final var font = mock(Font.class);
        final var splitter = new StringSplitter((codePoint, style) -> 1);
        when(font.split(any(FormattedText.class), anyInt())).thenAnswer(call -> splitter
            .splitLines((FormattedText) call.getArgument(0), (int) call.getArgument(1), Style.EMPTY).stream()
            .map(Language.getInstance()::getVisualOrder).toList());
        return font;
    }

    private static String plain(final FormattedCharSequence text) {
        final var result = new StringBuilder();
        text.accept((index, style, codePoint) -> { result.appendCodePoint(codePoint); return true; });
        return result.toString();
    }
}
