/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

public interface IBedrockRidingJump {
    /**
     * Runs this tick's riding jump charge before the vehicle moves. The rider's own movement step then skips it.
     *
     * @param wasJumping whether jump was held before this tick's input poll
     */
    void viaFabricPlusBedrock$stepRidingJumpBeforeVehicle(boolean wasJumping);
}
