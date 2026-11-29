/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockMapIcons;

/** The native Bedrock icon that replaces a map decoration's Java sprite, or null. */
public interface IBedrockMapDecorationIcon {
    BedrockMapIcons.Icon viaFabricPlusBedrock$icon();

    void viaFabricPlusBedrock$setIcon(BedrockMapIcons.Icon icon);
}
