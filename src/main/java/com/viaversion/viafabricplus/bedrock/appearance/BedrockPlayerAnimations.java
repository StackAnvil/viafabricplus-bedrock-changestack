/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.util.concurrent.CompletableFuture;

/** Keeps native hand animation availability independent of custom body animations. */
public final class BedrockPlayerAnimations {
    private final CompletableFuture<BedrockActorAnimation> animations;
    private final boolean animateBody;
    private BedrockActorAnimation.Playback playback;

    public BedrockPlayerAnimations(final CompletableFuture<BedrockActorAnimation> animations, final boolean animateBody) {
        this.animations = animations;
        this.animateBody = animateBody;
    }

    public BedrockActorAnimation.Playback body() {
        return this.animateBody ? this.nativePlayback() : null;
    }

    public BedrockActorAnimation.Playback firstPerson(final BedrockActorAnimation.Playback preferred, final boolean alwaysUseJavaHand) {
        if (alwaysUseJavaHand) return null;
        return preferred != null ? preferred : this.nativePlayback();
    }

    private BedrockActorAnimation.Playback nativePlayback() {
        if (!this.animations.isDone() || this.animations.isCompletedExceptionally()) return null;
        if (this.playback == null) this.playback = this.animations.join().playback();
        return this.playback;
    }
}
