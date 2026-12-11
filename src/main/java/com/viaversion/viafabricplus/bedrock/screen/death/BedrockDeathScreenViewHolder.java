/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.death;

/**
 * A death screen that holds a native view. Mixin keeps only one {@code removed} override per target class, so the
 * screen's single override hides the view through this interface.
 */
public interface BedrockDeathScreenViewHolder {
    void viaFabricPlusBedrock$hideView();
}
