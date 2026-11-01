/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

/** Screens whose layout and input use the target Bedrock GuiData viewport. */
public interface NativeUiScreen {
    default boolean closeOnPlayerHurt() { return false; }

    default NativeUiViewport nativeViewport() { return NativeUiViewport.current(); }
}
