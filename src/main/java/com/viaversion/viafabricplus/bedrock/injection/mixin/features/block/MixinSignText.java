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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockSignText;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SignText.class)
public abstract class MixinSignText implements IBedrockSignText {
    @Unique private boolean viaFabricPlusBedrock$persistFormatting = true;
    @Unique private boolean viaFabricPlusBedrock$fullBright;

    @Override
    public boolean viaFabricPlusBedrock$persistFormatting() {
        return this.viaFabricPlusBedrock$persistFormatting;
    }

    @Override
    public boolean viaFabricPlusBedrock$fullBright() {
        return this.viaFabricPlusBedrock$fullBright;
    }

    @Override
    public void viaFabricPlusBedrock$readFlags(final ValueInput face) {
        // Match SignBlockEntityRewriter.PERSIST_FORMATTING_TAG and FULL_BRIGHT_TAG in ViaBedrock.
        this.viaFabricPlusBedrock$persistFormatting = face.getBooleanOr("viabedrock:persist_formatting", true);
        this.viaFabricPlusBedrock$fullBright = face.getBooleanOr("viabedrock:full_bright", false);
    }
}
