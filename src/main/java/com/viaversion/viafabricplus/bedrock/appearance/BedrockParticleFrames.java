/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.util.List;
import java.util.function.Predicate;

/** Removes dead emitters before capturing the native manager's update batch. */
final class BedrockParticleFrames {
    private BedrockParticleFrames() {}

    static <T> List<T> batch(final List<T> emitters, final Predicate<T> alive) {
        int index = 0;
        while (index < emitters.size()) {
            if (alive.test(emitters.get(index))) {
                index++;
            } else {
                final T last = emitters.removeLast();
                if (index < emitters.size()) emitters.set(index, last);
            }
        }
        return List.copyOf(emitters);
    }
}
