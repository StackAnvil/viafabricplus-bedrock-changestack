/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockUiContext;
import com.viaversion.viaversion.libs.gson.JsonElement;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonParser;
import com.viaversion.viaversion.libs.gson.JsonPrimitive;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryAction;
import net.raphimc.viabedrock.api.model.NativeBundleAction;
import net.raphimc.viabedrock.api.model.NativeBundleResult;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryMessage;
import net.raphimc.viabedrock.api.model.NativePlayerInventoryResult;
import net.raphimc.viabedrock.api.resourcepack.ui.ContainerUi;
import net.raphimc.viabedrock.api.resourcepack.ui.BundleTooltipUi;
import net.raphimc.viabedrock.api.resourcepack.ui.PlayerInventoryUi;
import net.raphimc.viabedrock.api.resourcepack.ui.UiBindings;
import net.raphimc.viabedrock.protocol.model.InventoryOptions;

/** One installed menu retains its actual catalog and serializes edits against acknowledged snapshots. */
final class NativePlayerPresentation implements NativeInventoryPresentation {
    private final LongSupplier clock;
    private NativePlayerInventoryMessage message;
    private PlayerInventoryUi program;
    private PlayerInventoryUi.State state;
    private Map<Integer, ItemStack> previews;
    private Map<Integer, ItemStack> craftingPreview;
    private Map<String, UiBindings.Window> windows = Map.of();
    private long revision;
    private long sequence;
    private NativePlayerInventoryAction pending;
    private NativeBundleAction pendingBundle;
    private long sentAt;
    private String queuedQuery;
    private boolean retired;
    private String selectedCollection = "";
    private int selectedIndex = -1;
    private final Set<String> selectionIndependent = new HashSet<>();
    private List<Object> selectionTemplate = List.of(), selectionInputs = List.of();
    private com.viaversion.viaversion.libs.gson.JsonObject selectionScene;
    private String selectionCollection = "";
    private int selectionIndex = -1;
    private final NativeInventoryHelp help = new NativeInventoryHelp(topic -> this.program.help(this.helpCreative, topic));
    private boolean helpCreative;

    NativePlayerPresentation(final NativePlayerInventoryMessage message, final Map<Integer, ItemStack> previews,
                             final Map<Integer, ItemStack> craftingPreview, final LongSupplier clock) {
        this.clock = clock;
        this.replace(message, message.state(), previews, craftingPreview);
    }

    private void replace(final NativePlayerInventoryMessage message, final PlayerInventoryUi.State state,
                         final Map<Integer, ItemStack> previews,
                         final Map<Integer, ItemStack> craftingPreview) {
        if (!previews.keySet().equals(message.items().keySet()) || previews.values().stream().anyMatch(ItemStack::isEmpty))
            throw new IllegalArgumentException("Player previews differ from the retained collection");
        final Map<Integer, ItemStack> owned = new HashMap<>();
        previews.forEach((id, item) -> owned.put(id, item.copy()));
        if (!craftingPreview.keySet().equals(message.craftingPreview().keySet()) || craftingPreview.values().stream().anyMatch(ItemStack::isEmpty))
            throw new IllegalArgumentException("Crafting previews differ from the retained recipe");
        final Map<Integer, ItemStack> ghosts = new HashMap<>();
        craftingPreview.forEach((slot, item) -> ghosts.put(slot, item.copy()));
        // Snapshot revisions retain the same program view while the UI context and family are unchanged.
        final boolean sameProgram = this.message != null && this.message.context() == message.context()
                && this.state != null && this.state.workbench() == state.workbench();
        if (!sameProgram) {
            final var context = BedrockUiContext.program(message.context());
            if (context == null) throw new IllegalArgumentException("Player inventory belongs to another UI program");
            this.program = message.ui(context);
        }
        // A republished but identical snapshot keeps the revision, so the screen does not rebuild its scene.
        final boolean unchanged = sameProgram && this.state.equals(state)
                && sameStacks(this.previews, owned) && sameStacks(this.craftingPreview, ghosts);
        if (this.message != null && !this.state.cells().equals(state.cells())) this.select("", -1);
        this.message = message;
        this.state = state;
        this.previews = Map.copyOf(owned);
        this.craftingPreview = Map.copyOf(ghosts);
        if (!unchanged) this.revision++;
    }

    private static boolean sameStacks(final Map<Integer, ItemStack> first, final Map<Integer, ItemStack> second) {
        if (first.size() != second.size()) return false;
        for (final var entry : first.entrySet()) {
            final ItemStack other = second.get(entry.getKey());
            if (other == null || !ItemStack.matches(entry.getValue(), other)) return false;
        }
        return true;
    }

    boolean update(final NativePlayerInventoryMessage message, final Map<Integer, ItemStack> previews,
                   final Map<Integer, ItemStack> craftingPreview) {
        if (this.retired || message.menuId() != this.message.menuId() || message.opening() != this.message.opening()
                || message.revision() <= this.message.revision()
                || this.message.generation() != 0 && message.generation() != this.message.generation()) return false;
        final var state = message.state();
        if (state.workbench() != this.state.workbench()) return false;
        this.replace(message, state, previews, craftingPreview);
        return true;
    }

    NativePlayerInventoryMessage message() { return this.message; }
    PlayerInventoryUi.State state() { return this.state; }
    boolean idle() { return !this.retired && this.pending == null && this.pendingBundle == null; }
    boolean expired() { return (this.pending != null || this.pendingBundle != null) && this.clock.getAsLong() - this.sentAt >= 10_000_000_000L; }
    void retire() { this.retired = true; this.pending = null; this.pendingBundle = null; this.queuedQuery = null; }
    String query() { return this.queuedQuery != null ? this.queuedQuery : this.pending != null && this.pending.kind() == NativePlayerInventoryAction.Kind.SEARCH
            ? this.pending.query() : this.state.query(); }

    boolean windows(final Map<String, UiBindings.Window> windows) {
        final var replacement = Map.copyOf(windows);
        if (this.windows.equals(replacement)) return false;
        this.windows = replacement;
        return true;
    }

    boolean helping() { return this.help.active(); }

    NativeInventoryHelp help() { return this.help; }

    void openHelp() {
        if (this.retired || this.helping()) return;
        this.helpCreative = this.state.creative();
        this.help.open(this.helpCreative ? 47 : 5);
    }

    boolean closeHelp() { return this.help.close(); }

    void helpTopic(final int index) {
        if (!this.retired) this.help.select(index);
    }

    boolean select(final String collection, final int index) {
        if (this.selectedCollection.equals(collection) && this.selectedIndex == index) return false;
        // Hover selects a cell on every move. When neither cell's collection draws the selection, the scene stays
        // the same, so the screen keeps it instead of resolving the whole program again.
        final boolean drawn = !this.selectionIndependent(this.selectedCollection) || !this.selectionIndependent(collection);
        this.selectedCollection = collection;
        this.selectedIndex = index;
        if (drawn) this.revision++;
        return true;
    }

    private boolean selectionIndependent(final String collection) {
        return collection.isEmpty() || this.selectionIndependent.contains(collection);
    }

    /**
     * Learns which collections never draw the selected cell. Authored cells bind a selection variable from their
     * template, so a collection either draws every cell's selection or none of them. A resolve that differs from the
     * previous one only in the selection and yields the same scene shows that both selections' collections ignore it.
     */
    private void learnSelection(final com.viaversion.viaversion.libs.gson.JsonObject scene, final List<Object> inputs,
                                final List<Object> template) {
        if (!template.equals(this.selectionTemplate)) {
            this.selectionTemplate = template;
            this.selectionIndependent.clear();
        } else if (inputs.equals(this.selectionInputs) && scene.equals(this.selectionScene)
                && !(this.selectedCollection.equals(this.selectionCollection) && this.selectedIndex == this.selectionIndex)) {
            if (!this.selectedCollection.isEmpty()) this.selectionIndependent.add(this.selectedCollection);
            if (!this.selectionCollection.isEmpty()) this.selectionIndependent.add(this.selectionCollection);
        }
        this.selectionInputs = inputs;
        this.selectionScene = scene;
        this.selectionCollection = this.selectedCollection;
        this.selectionIndex = this.selectedIndex;
    }

    boolean deselect(final String collection, final int index) {
        return this.selectedCollection.equals(collection) && this.selectedIndex == index && this.select("", -1);
    }

    void query(final String value, final Consumer<NativePlayerInventoryAction> sender) {
        if (this.retired) return;
        if (!value.equals(this.query())) this.revision++;
        this.queuedQuery = value;
        this.flush(sender);
    }

    void flush(final Consumer<NativePlayerInventoryAction> sender) {
        if (!this.idle() || this.queuedQuery == null) return;
        final String query = this.queuedQuery;
        this.queuedQuery = null;
        if (!query.equals(this.state.query())) this.send(NativePlayerInventoryAction.Kind.SEARCH, -1, query, null, sender);
    }

    boolean send(final NativePlayerInventoryAction.Kind kind, final int target, final String query,
                 final InventoryOptions options, final Consumer<NativePlayerInventoryAction> sender) {
        if (!this.idle()) return false;
        final var message = this.message;
        final var action = new NativePlayerInventoryAction(message.menuId(), message.opening(), message.generation(), message.revision(),
                this.sequence = Math.incrementExact(this.sequence), kind, target, query, options);
        this.pending = action;
        this.sentAt = this.clock.getAsLong();
        sender.accept(action);
        return true;
    }

    boolean result(final NativePlayerInventoryResult result) {
        if (this.retired || this.pending == null && this.pendingBundle == null) return false;
        final long opening = this.pendingBundle == null ? this.pending.opening() : this.pendingBundle.opening();
        final long generation = this.pendingBundle == null ? this.pending.generation() : this.pendingBundle.generation();
        final long request = this.pendingBundle == null ? this.pending.request() : this.pendingBundle.request();
        if (result.opening() != opening || result.generation() != generation || result.request() != request) return false;
        if (!result.accepted() && this.pending != null && this.pending.kind() == NativePlayerInventoryAction.Kind.SEARCH && this.queuedQuery == null)
            this.queuedQuery = this.pending.query();
        this.pending = null;
        this.pendingBundle = null;
        this.revision++;
        return true;
    }

    boolean result(final NativeBundleResult result, final Consumer<NativeBundleResult.Sound> sounds) {
        if (this.pendingBundle == null) return false;
        if (result.sound() != NativeBundleResult.Sound.NONE
                && (this.pendingBundle.kind() == NativeBundleAction.Kind.SECONDARY) != (result.sound() == NativeBundleResult.Sound.REMOVE_ONE)) return false;
        if (!this.result(result.result())) return false;
        if (result.sound() != NativeBundleResult.Sound.NONE) sounds.accept(result.sound());
        return true;
    }

    boolean bundle(final String collection, final int index, final NativeBundleAction.Kind kind, final int tooltipMode,
                   final Consumer<NativeBundleAction> sender) {
        return this.bundle(collection, index, kind, tooltipMode, -1, sender);
    }

    boolean bundle(final String collection, final int index, final NativeBundleAction.Kind kind, final int tooltipMode,
                   final int selectedCell, final Consumer<NativeBundleAction> sender) {
        if (!this.idle() || this.message.generation() <= 0) return false;
        final var message = this.message;
        final var action = new NativeBundleAction(message.menuId(), message.opening(), message.generation(), message.revision(),
                Math.incrementExact(this.sequence), collection, index, kind, tooltipMode, selectedCell);
        this.sequence = action.request();
        this.pendingBundle = action;
        this.sentAt = this.clock.getAsLong();
        sender.accept(action);
        return true;
    }

    @Override public long revision() { return this.revision + this.help.revision(); }

    @Override
    public Frame resolve(final int menuId, final String title, final List<ContainerUi.Slot> slots,
                         final Map<String, JsonElement> cursor, final Boolean showTags, final BundleTooltipUi.View tooltip) {
        if (menuId != this.message.menuId() || this.retired) throw new IllegalArgumentException("Retired player menu");
        if (this.helping()) return new Frame(this.help.resolve(), 46, Map.of(), Map.of());
        final var source = this.state;
        final var cells = source.cells().stream().map(cell -> {
            final Map<String, JsonElement> values = new HashMap<>(NativeInventoryItemPresentation.values(this.previews.get(cell.id()), false, showTags));
            values.putAll(cell.presentation());
            return new PlayerInventoryUi.Cell(cell.id(), cell.sourceId(), cell.groupIndex(), cell.modifier(), cell.availability(),
                    cell.quantity(), cell.disabled(), cell.needsTable(), cell.groupName(), values);
        }).toList();
        final var state = new PlayerInventoryUi.State(source.workbench(), source.creative(), source.inventoryLayout(), source.craftingLayout(), source.leftTab(), source.rightTab(),
                source.filtering(), this.query(), source.tabLabel(), source.craftingLabel(), source.categoryCounts(), cells, this.selectedCollection, this.selectedIndex);
        final Map<Integer, ItemStack> ghosts = new HashMap<>();
        final var displayedSlots = slots.stream().map(slot -> {
            final var ghost = this.craftingPreview.get(slot.javaSlot());
            if (ghost == null || slot.presentation().get("#inventory_stack_count").getAsInt() != 0) return slot;
            final Map<String, JsonElement> values = new HashMap<>(slot.presentation());
            values.putAll(NativeInventoryItemPresentation.values(ghost, false, showTags));
            values.put("#container_item_background", new JsonPrimitive(3));
            ghosts.put(slot.javaSlot(), ghost);
            return new ContainerUi.Slot(slot.javaSlot(), values);
        }).toList();
        final var scene = this.program.resolve(new PlayerInventoryUi.MenuView(menuId, state, displayedSlots, cursor), this.windows, tooltip);
        this.learnSelection(scene, java.util.Arrays.asList(menuId, new PlayerInventoryUi.State(state.workbench(), state.creative(),
                        state.inventoryLayout(), state.craftingLayout(), state.leftTab(), state.rightTab(), state.filtering(), state.query(),
                        state.tabLabel(), state.craftingLabel(), state.categoryCounts(), state.cells(), "", -1),
                        displayedSlots, cursor, this.windows == null ? null : Map.copyOf(this.windows), tooltip),
                java.util.Arrays.asList(this.program, state.workbench(), state.creative(), state.inventoryLayout(), state.craftingLayout(),
                        state.leftTab(), state.rightTab(), state.filtering()));
        final Map<Integer, Set<String>> actions = new HashMap<>();
        final Map<Integer, ItemStack> visible = new HashMap<>();
        this.scope(scene.getAsJsonObject("root"), actions, visible);
        return new Frame(scene, 46, visible, actions, ghosts);
    }

    private void scope(final JsonObject node, final Map<Integer, Set<String>> actions, final Map<Integer, ItemStack> visible) {
        if (node.has("recipe_id")) {
            final int id = node.get("recipe_id").getAsInt();
            final var item = this.previews.get(id);
            if (item == null) throw new IllegalArgumentException("Unknown player cell");
            visible.put(id, item);
        }
        if (node.has("recipe_actions")) {
            final int id = node.get("recipe_id").getAsInt();
            final Set<String> values = actions.computeIfAbsent(id, ignored -> new HashSet<>());
            for (final var action : node.getAsJsonArray("recipe_actions")) values.add(action.getAsJsonObject().get("to_button_id").getAsString());
        }
        if (node.has("children")) for (final var child : node.getAsJsonArray("children")) this.scope(child.getAsJsonObject(), actions, visible);
    }
}
