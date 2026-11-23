/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocatorBarExperienceTest {
    private static final long SECOND = 1_000_000_000L;

    @Test
    void firstObservedExperienceAndLevelOnlyChangesHideTheLocatorForFiveSeconds() {
        final var experience = new LocatorBarExperience();
        assertTrue(experience.showsLocator(0, false, 0, 0F));
        assertFalse(experience.showsLocator(SECOND, false, 3, 0.5F));
        assertFalse(experience.showsLocator(6 * SECOND, false, 3, 0.5F));
        assertTrue(experience.showsLocator(6 * SECOND + 1, false, 3, 0.5F));
        assertFalse(experience.showsLocator(7 * SECOND, false, 4, 0.5F));
        assertTrue(experience.showsLocator(13 * SECOND, false, 4, 0.5F + Math.ulp(1F)));
    }

    @Test
    void creativeShowsTheLocatorAndDefersExperienceChangesUntilTheModeChanges() {
        final var experience = new LocatorBarExperience();
        assertTrue(experience.showsLocator(SECOND, true, 7, 0.25F));
        assertTrue(experience.showsLocator(20 * SECOND, true, 7, 0.25F));
        assertFalse(experience.showsLocator(20 * SECOND, false, 7, 0.25F));
        assertTrue(experience.showsLocator(26 * SECOND, false, 7, 0.25F));
    }
}
