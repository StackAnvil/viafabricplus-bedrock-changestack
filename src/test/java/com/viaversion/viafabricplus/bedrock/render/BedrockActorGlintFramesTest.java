package com.viaversion.viafabricplus.bedrock.render;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockActorGlintFramesTest {
    @AfterEach
    void clear() { BedrockActorGlintFrames.clear(); }

    @Test
    void retainsCapturedTimeAndOptionsForQueuedDrawsAfterReplacementAndDisconnect() {
        final var first = BedrockActorGlintFrames.begin(1.375F, .5F, .75F);
        final var before = first.sample(false, .5F, .5F);
        final var replacement = BedrockActorGlintFrames.begin(9F, 2F, .25F);
        assertSame(replacement, BedrockActorGlintFrames.current());
        assertNotEquals(before, replacement.sample(false, .5F, .5F));
        BedrockActorGlintFrames.clear();
        assertNull(BedrockActorGlintFrames.current());
        assertEquals(before, first.sample(false, .5F, .5F));
        assertEquals(1.375F, first.seconds());
        assertEquals(.5F, first.speed());
        assertEquals(.75F, first.strength());
    }

    @Test
    void keepsDimensionSignOutOfClockAndTextureTransforms() {
        final var frame = BedrockActorGlintFrames.begin(2.345F, .75F, .8F);
        final var overworld = frame.sample(false, .5F, 2F);
        final var nether = frame.sample(true, .5F, 2F);
        assertEquals(overworld.firstOffset(), nether.firstOffset());
        assertEquals(overworld.secondOffset(), nether.secondOffset());
        assertEquals(overworld.firstAngle(), nether.firstAngle());
        assertEquals(overworld.secondAngle(), nether.secondAngle());
        assertEquals(overworld.scaleU(), nether.scaleU());
        assertEquals(overworld.scaleV(), nether.scaleV());
        assertEquals(1F, overworld.tileAlpha());
        assertEquals(-1F, nether.tileAlpha());
    }
}
