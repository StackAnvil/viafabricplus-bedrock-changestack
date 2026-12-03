/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import net.raphimc.viabedrock.api.model.PlayerPosture;

public interface IBedrockPlayerPosture {

    PlayerPosture viaFabricPlusBedrock$posture();

    /** Reports the posture of the removed dead player, which Java no longer ticks. */
    void viaFabricPlusBedrock$reportDeadPosture(PlayerPosture posture);

}
