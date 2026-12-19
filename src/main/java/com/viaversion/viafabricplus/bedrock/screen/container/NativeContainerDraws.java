/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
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
