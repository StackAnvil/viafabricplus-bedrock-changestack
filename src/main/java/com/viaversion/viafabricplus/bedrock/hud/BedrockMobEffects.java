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

package com.viaversion.viafabricplus.bedrock.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.HudElement;

/** Classic effect columns shared by the gameplay HUD and authored controls. */
public final class BedrockMobEffects {
    public static final String RENDERER = "mob_effects_renderer";
    private static final String BACKGROUND = "textures/ui/hud_mob_effect_background";
    private static final String AMBIENT = "textures/ui/hud_mob_ambient_effect_background";
    private static final int ICON = 18;
    private static final int CELL = ICON + 4;

    private BedrockMobEffects() {}

    private record Effect(int id, String texture) {}
    private record Entry(int id, LocatorBarImages.Image icon, boolean ambient, int duration) {}

    private static final class Registry {
        static final Map<String, Effect> EFFECTS = effects();

        private static Map<String, Effect> effects() {
            final Map<String, Effect> result = new HashMap<>();
            final var mappings = BedrockProtocol.MAPPINGS;
            for (final var entry : mappings.getBedrockEffects().entrySet()) {
                final String name = entry.getKey();
                final String java = mappings.getBedrockToJavaEffects().get(name);
                // Both poison variants translate to the same Java effect. Only poison has an icon.
                if (java == null || name.equals("minecraft:fatal_poison") || name.equals("minecraft:instant_health")
                        || name.equals("minecraft:instant_damage") || name.equals("minecraft:saturation")) continue;
                result.put(java, new Effect(entry.getValue(), "textures/ui/" + name.substring(name.indexOf(':') + 1) + "_effect"));
            }
            return Map.copyOf(result);
        }
    }

    private static final Motion MOTION = new Motion();

    private static Effect iconEffect(final MobEffectInstance instance) {
        if (!instance.showIcon()) return null;
        final var key = instance.getEffect().unwrapKey();
        return key.isEmpty() ? null : Registry.EFFECTS.get(key.get().identifier().toString());
    }

    public static void tick() {
        final var player = Minecraft.getInstance().player;
        if (player == null) {
            clear();
            return;
        }
        if (player.getActiveEffects().isEmpty() && MOTION.progress.isEmpty()) return;
        final var active = new HashSet<Integer>();
        for (final var instance : player.getActiveEffects()) {
            final var effect = iconEffect(instance);
            if (effect != null && instance.getDuration() != 0) active.add(effect.id);
        }
        MOTION.tick(active);
    }

    public static void clear() {
        MOTION.progress.clear();
    }

    // One controller per session. A removed icon stops drawing but keeps its slot until it slides out.
    static final class Motion {
        private final TreeMap<Integer, Float> progress = new TreeMap<>();

        void tick(final Set<Integer> active) {
            for (final int id : active) this.progress.putIfAbsent(id, 0F);
            this.progress.replaceAll((id, value) -> {
                final float step = (1F - value) * .2F;
                return active.contains(id) ? Math.min(1F, value + (step + .05F)) : value - (step + .01F);
            });
            this.progress.values().removeIf(value -> value <= 0F);
        }

        int slot(final int id) {
            return this.progress.containsKey(id) ? this.progress.headMap(id).size() : -1;
        }

        float offset(final int id, final int column) {
            return 2 * ICON * (1F - this.progress.get(id)) * (column + 1);
        }
    }

    /** Return false before drawing if the gameplay HUD needs to keep the Java icons. */
    public static boolean draw(final GuiGraphicsExtractor graphics, final float left, final float width,
                               final float height, final float alpha) {
        if (BedrockHudVisibility.hidden(HudElement.StatusEffects)) return true;
        final var player = Minecraft.getInstance().player;
        if (player == null || player.getActiveEffects().isEmpty()) return false;
        final var images = BedrockLocatorBar.IMAGES;
        final var entries = new ArrayList<Entry>();
        for (final var instance : player.getActiveEffects()) {
            final var effect = iconEffect(instance);
            if (effect == null) continue;
            final var icon = images.image(effect.texture);
            if (icon == null) return false;
            entries.add(new Entry(effect.id, icon, instance.isAmbient(), instance.getDuration()));
        }
        if (entries.isEmpty()) return false;
        final var background = images.image(BACKGROUND);
        final var ambient = images.image(AMBIENT);
        if (background == null || ambient == null) return false;
        entries.sort(Comparator.comparingInt(Entry::id));
        final int rows = ((int) height - 3 * CELL) / CELL;
        if (rows <= 0) return true;
        for (final var entry : entries) {
            final int i = MOTION.slot(entry.id);
            if (i < 0) continue;
            final int column = i / rows;
            // The classic renderer uses the control's right edge and the screen's safe top.
            final float x = (int) left + (int) width - 16 - ICON - column * CELL + MOTION.offset(entry.id, column);
            final int y = CELL + i % rows * CELL;
            (entry.ambient ? ambient : background).draw(graphics, x - 2, y - 2, CELL, CELL, color(alpha));
            entry.icon.draw(graphics, x, y, ICON, ICON, color(alpha * opacity(entry.duration, entry.ambient)));
        }
        return true;
    }

    private static int color(final float alpha) {
        return 0xFFFFFF | Math.round(255 * Math.clamp(alpha, 0F, 1F)) << 24;
    }

    static float opacity(final int ticks, final boolean ambient) {
        if (ambient || ticks == -1 || ticks >= 200) return 1F;
        return .5F + .25F * Mth.cos(ticks * (float) Math.PI / 5F);
    }
}
