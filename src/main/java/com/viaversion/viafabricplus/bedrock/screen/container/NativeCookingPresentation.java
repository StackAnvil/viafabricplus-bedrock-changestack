/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viaversion.libs.gson.JsonElement;
import com.viaversion.viaversion.libs.gson.JsonParser;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.api.model.NativeCookingMessage;
import net.raphimc.viabedrock.api.model.NativeCookingProgress;
import net.raphimc.viabedrock.api.resourcepack.ui.ContainerUi;
import net.raphimc.viabedrock.api.resourcepack.ui.CookingUi;

/** Authority and progress stay server-owned; genuine client stacks supply rendering and hover data. */
final class NativeCookingPresentation implements NativeInventoryPresentation {
    private NativeCookingMessage message;
    private CookingUi program;
    private CookingUi.MenuView view;
    private Map<Integer, ItemStack> recipes;
    private CookingUi.Progress progress;
    private long dataRevision = -1;
    private long revision;

    NativeCookingPresentation(final NativeCookingMessage message, final Map<Integer, ItemStack> recipes) {
        this.replace(message, recipes);
    }

    boolean update(final NativeCookingMessage message, final Map<Integer, ItemStack> recipes) {
        if (message.menuId() != this.message.menuId() || message.sequence() != this.message.sequence()
                || message.updateSequence() <= this.message.updateSequence()
                || message.view().family() != this.view.family()) return false;
        this.replace(message, recipes);
        return true;
    }

    private void replace(final NativeCookingMessage message, final Map<Integer, ItemStack> recipes) {
        if (!recipes.keySet().equals(message.recipeItems().keySet()) || recipes.values().stream().anyMatch(ItemStack::isEmpty))
            throw new IllegalArgumentException("Cooking previews differ from the authoritative catalog");
        final var program = CookingUi.fromProgram(JsonParser.parseString(message.program()).getAsJsonObject());
        final var view = message.view();
        final Map<Integer, ItemStack> copies = new HashMap<>();
        recipes.forEach((id, item) -> copies.put(id, item.copy()));
        this.message = message;
        this.program = program;
        this.view = view;
        this.recipes = Map.copyOf(copies);
        this.progress = view.progress();
        this.dataRevision = -1;
        this.revision++;
    }

    boolean update(final NativeCookingProgress update) {
        if (update.menuId() != this.message.menuId() || update.sequence() != this.message.sequence()
                || update.updateSequence() != this.message.updateSequence() || update.dataRevision() <= this.dataRevision) return false;
        this.progress = update.progress();
        this.dataRevision = update.dataRevision();
        this.revision++;
        return true;
    }

    NativeCookingMessage message() { return this.message; }

    @Override public long revision() { return this.revision; }

    @Override
    public Frame resolve(final int menuId, final String title, final List<ContainerUi.Slot> slots,
                         final Map<String, JsonElement> cursor, final Boolean showTags) {
        if (menuId != this.message.menuId()) throw new IllegalArgumentException("Cooking view belongs to another menu");
        final var source = this.view.book();
        final var catalog = source.catalog().stream().map(recipe -> {
            final Map<String, JsonElement> values = new HashMap<>(NativeInventoryItemPresentation.values(this.recipes.get(recipe.id()), false, showTags));
            values.putAll(recipe.presentation());
            return new CookingUi.Recipe(recipe.id(), recipe.uniqueId(), recipe.priority(), recipe.unlocked(), recipe.outputName(), recipe.evaluation(), values);
        }).toList();
        final var book = new CookingUi.Book(source.layout(), source.forcedRecipeBookLayout(), source.tab(), source.filtering(),
                source.foodCount(), source.itemCount(), source.blockCount(), source.tabLabel(), source.searchText(), source.selection(), catalog, source.visibleRecipes());
        final var scene = this.program.resolve(new CookingUi.MenuView(menuId, this.view.family(), this.view.title(), slots, cursor, this.progress, book));
        CookingUi.actionScope(scene, book);
        return new Frame(scene, 3, this.recipes);
    }
}
