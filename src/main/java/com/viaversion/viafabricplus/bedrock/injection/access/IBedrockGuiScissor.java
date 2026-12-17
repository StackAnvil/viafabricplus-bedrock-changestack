/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScissor;

public interface IBedrockGuiScissor {
    NativeUiScissor viaFabricPlusBedrock$scissor();
    void viaFabricPlusBedrock$scissor(NativeUiScissor scissor);
}
