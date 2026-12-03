/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

/** Native structure editor settings that the Java block entity has no fields for. */
public interface IBedrockStructureBlockSettings {
    boolean viaFabricPlusBedrock$removeBlocks();
    int viaFabricPlusBedrock$redstoneSaveMode();
    int viaFabricPlusBedrock$animationMode();
    float viaFabricPlusBedrock$animationSeconds();
}
