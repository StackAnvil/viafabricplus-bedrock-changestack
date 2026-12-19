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

package com.viaversion.viafabricplus.bedrock.screen.npc;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import java.net.URI;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Retain original sparse command indices and retire replaced scenes without sending an exit. */
final class BedrockNpcConversation {
    private final BedrockNpcScene scene;
    private final Set<NativeUiScene.Node> controls = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean retired;

    BedrockNpcConversation(final BedrockNpcScene scene) {
        this.scene = scene;
        this.collect(scene.root());
    }

    BedrockNpcScene scene() { return this.scene; }
    boolean current() { return !this.retired; }
    void retire() { this.retired = true; }

    boolean activate(final NativeUiScene.Node node, final IntConsumer response, final Consumer<URI> openLink) {
        if (this.retired || !this.controls.contains(node)) return false;
        if (node.has("url")) {
            openLink.accept(BedrockNpcScene.link(node));
            return false;
        }
        if (!node.has("action")) return false;
        this.retired = true;
        response.accept(node.action());
        return true;
    }

    void cancel(final IntConsumer response) {
        if (this.retired) return;
        this.retired = true;
        response.accept(-1);
    }

    private void collect(final NativeUiScene.Node node) {
        if (node.interactive()) this.controls.add(node);
        node.children().forEach(this::collect);
    }
}
