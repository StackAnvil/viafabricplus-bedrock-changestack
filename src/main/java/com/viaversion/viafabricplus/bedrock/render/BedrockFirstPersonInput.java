/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockQueryLayer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Supplies the native hand renderer's inputs to its independent actor graph. */
final class BedrockFirstPersonInput {
    private BedrockFirstPersonInput() {
    }

    static BedrockActorAnimation.Frame bind(final BedrockActorAnimation.Frame actor, final BedrockItemAnimation items,
                                            final float oldMainHeight, final float mainHeight,
                                            final float oldOffHeight, final float offHeight,
                                            final float partialTick) {
        // Hand rendering retains the previous stack while the equipped slot changes.
        final var queries = new HashMap<String, Object>(items.queries());
        final Map<String, Object> variables = new HashMap<>(actor.variables());
        final var context = new HashMap<>(actor.context());
        // Java's hand submission has no native VR pose source.
        variables.put("is_using_vr", 0F);
        // Native clears actor, head, and body rotations while rendering hands. Camera pitch remains a variable.
        queries.put("target_x_rotation", 0F);
        queries.put("target_y_rotation", 0F);
        queries.put("head_x_rotation", 0F);
        variables.put("player_arm_height", oldMainHeight + (mainHeight - oldMainHeight) * partialTick);
        context.put("player_offhand_arm_height", oldOffHeight + (offHeight - oldOffHeight) * partialTick);
        final var query = actor.queries().get("get_default_bone_pivot");
        if (query instanceof BedrockActorAnimation.Query pivot) {
            variables.put("short_arm_offset_right", 22F - ((Number) pivot.evaluate(List.of("rightarm", 1))).floatValue());
            variables.put("short_arm_offset_left", 22F - ((Number) pivot.evaluate(List.of("leftarm", 1))).floatValue());
        }
        // Layered over the actor queries, which every first-person frame would otherwise copy.
        return new BedrockActorAnimation.Frame(BedrockQueryLayer.owning(actor.queries(), queries), variables, context);
    }
}
