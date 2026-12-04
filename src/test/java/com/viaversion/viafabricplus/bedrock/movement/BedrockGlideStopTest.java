package com.viaversion.viafabricplus.bedrock.movement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockGlideStopTest {
    @Test
    void jumpPressStopsAGlideFromTheEleventhFrameAfterItsStart() {
        // Paired 1.26.60.5 captures: presses 5, 9 and 10 frames after StartGliding kept the glide;
        // presses 11, 20 and 22 frames after it sent StopGliding on the press frame.
        for (final int frames : new int[]{0, 5, 9, 10}) {
            assertFalse(BedrockGlideStop.stopsOnJumpPress(frames), "frame " + frames);
        }
        for (final int frames : new int[]{11, 20, 22}) {
            assertTrue(BedrockGlideStop.stopsOnJumpPress(frames), "frame " + frames);
        }
    }
}
