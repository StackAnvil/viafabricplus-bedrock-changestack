/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.cube.converter.model.element.Parent;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;

/** Prepared held geometry ancestry, with binding expressions resolved separately each frame. */
final class BedrockHeldAttachableBindings {
    private final List<List<Bone>> ancestry;

    BedrockHeldAttachableBindings(final BedrockGeometryModel geometry) {
        this(geometry, Set.of());
    }

    BedrockHeldAttachableBindings(final BedrockGeometryModel geometry, final Set<String> textureMeshBones) {
        if (geometry == null) {
            this.ancestry = null;
            return;
        }
        final Map<String, Parent> bones = new HashMap<>();
        geometry.getParents().forEach(bone -> bones.put(bone.getName(), bone));
        final List<List<Bone>> ancestry = new ArrayList<>();
        for (final Parent bone : geometry.getParents()) {
            if (bone.getCubes().isEmpty() && !textureMeshBones.contains(bone.getName())) continue;
            final List<Bone> chain = new ArrayList<>();
            final Set<String> visited = new HashSet<>();
            Parent ancestor = bone;
            while (ancestor != null) {
                if (!visited.add(ancestor.getName())) {
                    this.ancestry = null;
                    return;
                }
                final String name = ancestor.getName();
                final String copiedName = name.replace("_", "");
                chain.add(new Bone(name, copiedName.equalsIgnoreCase("rightitem") || copiedName.equalsIgnoreCase("leftitem")));
                ancestor = bones.get(ancestor.getParent());
            }
            ancestry.add(List.copyOf(chain));
        }
        this.ancestry = List.copyOf(ancestry);
    }

    boolean hasBindingPath(final Set<String> declarations) {
        return this.ancestry != null && !this.ancestry.isEmpty() && this.ancestry.stream()
                .allMatch(chain -> chain.stream().anyMatch(bone -> bone.copiedItem() || declarations.contains(bone.name())));
    }

    Optional<Set<String>> ownerBones(final Map<String, String> bindings) {
        if (this.ancestry == null) return Optional.empty();
        final Set<String> owners = new HashSet<>();
        for (final List<Bone> chain : this.ancestry) {
            String owner = null;
            for (final Bone bone : chain) {
                owner = bindings.get(bone.name());
                if (owner != null) break;
                if (bone.copiedItem()) {
                    owner = bone.name();
                    break;
                }
            }
            if (owner == null || owner.isBlank()) return Optional.empty();
            owners.add(owner);
        }
        return owners.isEmpty() ? Optional.empty() : Optional.of(Set.copyOf(owners));
    }
    private record Bone(String name, boolean copiedItem) {}
}
