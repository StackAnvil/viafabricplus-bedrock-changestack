/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NativeBeaconSelectionTest {

    @Test
    void confirmSendsTheSelectionAndStaysLockedUntilItChanges() {
        // A native 1.26.60.5 capture sent BeaconPayment(1, 1) for speed with speed II, then kept the screen open with
        // confirm locked despite a second payment.
        final var selection = new NativeBeaconSelection();
        assertEquals(NativeBeaconSelection.Action.NONE, selection.press("speed", 4, true));
        assertEquals(NativeBeaconSelection.Action.NONE, selection.press("extra", 4, true));
        assertEquals(List.of(4, 1, 1, 1), selection.data(4));
        assertEquals(NativeBeaconSelection.Action.CONFIRM, selection.press("confirm", 4, true));
        assertEquals(List.of(4, 1, 1, 0), selection.data(4));
        assertEquals(NativeBeaconSelection.Action.NONE, selection.press("confirm", 4, true));
        selection.press("haste", 4, true);
        // The stale secondary stays until the player picks a secondary effect again.
        assertEquals(List.of(4, 2, 1, 1), selection.data(4));
        assertEquals(NativeBeaconSelection.Action.CLOSE, selection.press("cancel", 4, true));
    }

    @Test
    void lockedEffectsAndAMissingPaymentIgnoreThePress() {
        final var selection = new NativeBeaconSelection();
        selection.block(0, 0);
        assertEquals(NativeBeaconSelection.Action.NONE, selection.press("strength", 2, true));
        assertEquals(NativeBeaconSelection.Action.NONE, selection.press("extra", 2, true));
        assertEquals(List.of(2, 0, 0, 0), selection.data(2));
        selection.press("jump", 2, true);
        assertEquals(NativeBeaconSelection.Action.NONE, selection.press("confirm", 2, false));
        assertEquals(NativeBeaconSelection.Action.CONFIRM, selection.press("confirm", 2, true));
    }
}
