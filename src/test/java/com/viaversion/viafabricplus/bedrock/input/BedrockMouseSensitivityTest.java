/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockMouseSensitivityTest {
    /** Native Bedrock 1.26.60.5 yaw per raw mouse count, measured with /tp displacement at FOV 60. */
    @ParameterizedTest
    @CsvSource({"0.0, 0.00759", "0.25, 0.11434", "0.5, 0.25984", "0.75, 0.44352", "1.0, 0.66234"})
    void javaTurnMatchesMeasuredNativeTurn(final double sensitivity, final double nativeDegreesPerCount) {
        final double f = BedrockMouseSensitivity.javaSensitivity(sensitivity) * 0.6000000238418579D + 0.20000000298023224D;
        final double javaDegreesPerCount = f * f * f * 8.0D * 0.15D;
        assertEquals(nativeDegreesPerCount, javaDegreesPerCount, 0.0005D);
    }
}
