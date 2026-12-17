/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryItemStyle;

/** Each extracted item retains its own appearance independently of the cached model texture. */
public interface IBedrockGuiItemStyle {
    NativeInventoryItemStyle viaFabricPlusBedrock$itemStyle();
    void viaFabricPlusBedrock$itemStyle(NativeInventoryItemStyle style);
}
