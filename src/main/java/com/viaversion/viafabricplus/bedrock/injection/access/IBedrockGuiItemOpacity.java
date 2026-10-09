/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

/** Opacity belongs to each extracted item, independently of its cached model texture. */
public interface IBedrockGuiItemOpacity {
    float stackanvil$itemOpacity();
    void stackanvil$itemOpacity(float opacity);
}
