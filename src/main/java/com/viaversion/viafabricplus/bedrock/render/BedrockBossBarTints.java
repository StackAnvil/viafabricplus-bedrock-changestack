/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeBossBarTints;
import org.jetbrains.annotations.Nullable;

/**
 * The native tint of each shown Bedrock boss bar. The Bedrock client draws the gray bar's progress multiplied by the
 * tint over an untinted gray background, which matches Java's white bar sprites.
 */
public final class BedrockBossBarTints {
    public static final Identifier BACKGROUND = Identifier.withDefaultNamespace("boss_bar/white_background");
    public static final Identifier PROGRESS = Identifier.withDefaultNamespace("boss_bar/white_progress");
    private static final Map<UUID, Integer> TINTS = new HashMap<>();

    private BedrockBossBarTints() {
    }

    /** Replaces every tint with the server's latest snapshot of shown bars. */
    public static void accept(final NativeBossBarTints tints) {
        TINTS.clear();
        for (final NativeBossBarTints.Bar bar : tints.bars()) TINTS.put(bar.id(), bar.rgb());
    }

    public static void clear() {
        TINTS.clear();
    }

    /** The opaque ARGB tint for a Java boss event, or null to keep Java's colored bar. */
    public static @Nullable Integer argb(final UUID bar) {
        final Integer rgb = TINTS.get(bar);
        return rgb == null ? null : 0xFF000000 | rgb;
    }
}
