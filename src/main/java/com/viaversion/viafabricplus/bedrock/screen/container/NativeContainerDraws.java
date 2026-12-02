/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiAnimations;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPresentation;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.function.Predicate;

/** Retains painter traversal until layout, focus, component state, hover or opacity changes. */
final class NativeContainerDraws {
    private NativeUiLayout.Box root;
    private long inputRevision, opacityRevision, selectionRevision;
    private NativeUiScene.Node focused;
    private List<NativeUiPresentation.Draw> draws = List.of();
    // Traversal reads the pointer only through hover tests, so equal answers for the same boxes give the same draws.
    private final List<NativeUiLayout.Box> tested = new ArrayList<>();
    private final BitSet hovered = new BitSet();

    List<NativeUiPresentation.Draw> update(final NativeUiLayout.Box root, final double pointerX,
            final double pointerY, final NativeUiAnimations animations, final NativeContainerInput input, final long now) {
        return this.update(root, pointerX, pointerY, animations, input, now, _ -> false, 0);
    }

    /** Draws the selected cell's selection controls, which change with {@code selectionRevision}. */
    List<NativeUiPresentation.Draw> update(final NativeUiLayout.Box root, final double pointerX,
            final double pointerY, final NativeUiAnimations animations, final NativeContainerInput input, final long now,
            final Predicate<NativeUiScene.Node> selectedCell, final long selectionRevision) {
        final long inputRevision = input.visualRevision();
        final var focused = input.focusedForDrawing();
        if (this.root == root && this.inputRevision == inputRevision && this.focused == focused && this.selectionRevision == selectionRevision
                && this.opacityRevision == animations.opacityRevision() && this.sameHover(pointerX, pointerY)) return this.draws;
        this.tested.clear();
        this.hovered.clear();
        this.draws = NativeUiPresentation.draws(root, box -> {
            final boolean result = focused != null ? box.node() == focused : box.visibleBounds().contains(pointerX, pointerY);
            if (focused == null) {
                if (result) this.hovered.set(this.tested.size());
                this.tested.add(box);
            }
            return result;
        }, node -> animations.opacityAt(node, now), input::hasButtonState, selectedCell);
        this.root = root;
        this.selectionRevision = selectionRevision;
        this.inputRevision = inputRevision;
        this.focused = focused;
        // First-render tracks can start while collecting this frame.
        this.opacityRevision = animations.opacityRevision();
        return this.draws;
    }

    private boolean sameHover(final double pointerX, final double pointerY) {
        for (int index = 0; index < this.tested.size(); index++)
            if (this.tested.get(index).visibleBounds().contains(pointerX, pointerY) != this.hovered.get(index)) return false;
        return true;
    }
}
