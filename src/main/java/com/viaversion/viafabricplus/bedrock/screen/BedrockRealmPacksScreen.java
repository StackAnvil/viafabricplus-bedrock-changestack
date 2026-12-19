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

package com.viaversion.viafabricplus.bedrock.screen;

import static com.viaversion.viafabricplus.bedrock.features.realms.BedrockRealmData.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.bedrock.features.realms.BedrockRealmHubService;
import com.viaversion.viafabricplus.bedrock.features.realms.BedrockRealmPack;
import com.viaversion.viafabricplus.bedrock.features.realms.BedrockRealmTransfer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

final class BedrockRealmPacksScreen extends BedrockRealmPanelScreen {
    private final BedrockRealmHubService service;
    private final Predicate<String> can;
    private final Runnable changed;
    private JsonObject packs;
    private final int slot;
    private final Map<String, BedrockRealmPack> manifests = new ConcurrentHashMap<>();

    BedrockRealmPacksScreen(
            final BedrockRealmHubService service,
            final int slot,
            final Predicate<String> can,
            final Runnable changed) {
        super("Realm packs");
        this.service = service;
        this.slot = slot;
        this.can = can;
        this.changed = changed;
        this.global(new Control("Add pack", this.can.test("packs:edit"), this::add));
    }

    @Override
    protected CompletableFuture<List<Row>> fetch() {
        return this.service
                .packs()
                .thenApply(
                        response -> {
                            this.packs = result(response).deepCopy();
                            final List<Row> rows = new ArrayList<>();
                            for (final String kind : List.of("resourcePacks", "behaviorPacks")) {
                                for (final JsonElement value : array(this.packs, kind)) {
                                    if (!value.isJsonObject()) continue;
                                    final JsonObject pack = value.getAsJsonObject();
                                    final String id = text(pack, "packId");
                                    final JsonObject localization = object(pack, "localization");
                                    final String locale = text(localization, "defaultLocale");
                                    final String name =
                                            text(
                                                    object(
                                                            object(
                                                                    localization,
                                                                    "localeToPackText"),
                                                            locale),
                                                    "name");
                                    rows.add(
                                            this.row(
                                                    kind + ":" + id,
                                                    name.isBlank() ? id : name,
                                                    (kind.equals("resourcePacks")
                                                                    ? "Resources"
                                                                    : "Behavior")
                                                            + " · Position "
                                                            + number(pack, "position")
                                                            + " · Subpack "
                                                            + number(pack, "subpackIndex"),
                                                    new Control(
                                                            "Move up",
                                                            this.can.test("packs:edit")
                                                                    && number(pack, "position") > 0,
                                                            () -> this.move(kind, id)),
                                                    new Control(
                                                            "Variant",
                                                            this.can.test("packs:edit"),
                                                            () -> this.variants(kind, id)),
                                                    new Control(
                                                            "Remove",
                                                            this.can.test("packs:edit"),
                                                            () ->
                                                                    this.confirm(
                                                                            "Remove this pack?",
                                                                            "The Realm will no longer use this pack.",
                                                                            () -> {
                                                                                final JsonObject
                                                                                        next =
                                                                                                this
                                                                                                        .packs
                                                                                                        .deepCopy();
                                                                                array(next, kind)
                                                                                        .asList()
                                                                                        .removeIf(
                                                                                                item ->
                                                                                                        item
                                                                                                                        .isJsonObject()
                                                                                                                && id
                                                                                                                        .equals(
                                                                                                                                text(
                                                                                                                                        item
                                                                                                                                                .getAsJsonObject(),
                                                                                                                                        "packId")));
                                                                                return this.save(
                                                                                        next);
                                                                            },
                                                                            this.changed))));
                                }
                            }
                            return List.copyOf(rows);
                        });
    }

    private void add() {
        new BedrockRealmValueScreen(
                        "Add Realm pack",
                        "",
                        "Enter the full path of an exported .mcpack archive",
                        2048,
                        value -> {
                            try {
                                return Files.isRegularFile(Path.of(value));
                            } catch (RuntimeException error) {
                                return false;
                            }
                        },
                        value ->
                                CompletableFuture.supplyAsync(
                                                () -> {
                                                    try {
                                                        return BedrockRealmPack.read(
                                                                Path.of(value));
                                                    } catch (IOException error) {
                                                        throw new CompletionException(error);
                                                    }
                                                })
                                        .thenCompose(
                                                manifest ->
                                                        this.service
                                                                .uploadPacks(this.slot)
                                                                .thenCompose(
                                                                        response ->
                                                                                BedrockRealmTransfer
                                                                                        .uploadPack(
                                                                                                response,
                                                                                                Path
                                                                                                        .of(
                                                                                                                value)))
                                                                .thenCompose(
                                                                        _ -> {
                                                                            final JsonObject next =
                                                                                    this.packs
                                                                                            .deepCopy();
                                                                            final JsonArray values =
                                                                                    array(
                                                                                            next,
                                                                                            manifest
                                                                                                    .kind());
                                                                            values.asList()
                                                                                    .removeIf(
                                                                                            item ->
                                                                                                    item
                                                                                                                    .isJsonObject()
                                                                                                            && manifest.id()
                                                                                                                    .equals(
                                                                                                                            text(
                                                                                                                                    item
                                                                                                                                            .getAsJsonObject(),
                                                                                                                                    "packId")));
                                                                            values.add(
                                                                                    manifest
                                                                                            .settings(
                                                                                                    values
                                                                                                            .size()));
                                                                            next.add(
                                                                                    manifest.kind(),
                                                                                    values);
                                                                            return this.save(next)
                                                                                    .thenRun(
                                                                                            () ->
                                                                                                    this
                                                                                                            .manifests
                                                                                                            .put(
                                                                                                                    manifest
                                                                                                                            .id(),
                                                                                                                    manifest));
                                                                        })),
                        () -> {
                            this.changed.run();
                            this.reload();
                        })
                .open(this);
    }

    private void variants(final String kind, final String id) {
        if (this.manifests.containsKey(id)) {
            new VariantScreen(kind, id).open(this);
            return;
        }
        new BedrockRealmValueScreen(
                        "Pack variants",
                        "",
                        "Enter the full path of this pack's .mcpack archive",
                        2048,
                        value -> {
                            try {
                                return Files.isRegularFile(Path.of(value));
                            } catch (RuntimeException error) {
                                return false;
                            }
                        },
                        value ->
                                CompletableFuture.supplyAsync(
                                        () -> {
                                            try {
                                                final var manifest =
                                                        BedrockRealmPack.read(Path.of(value));
                                                if (!manifest.id().equals(id))
                                                    throw new IOException(
                                                            "This archive belongs to a different pack");
                                                this.manifests.put(id, manifest);
                                                return manifest;
                                            } catch (IOException error) {
                                                throw new CompletionException(error);
                                            }
                                        }),
                        () -> new VariantScreen(kind, id).open(this))
                .open(this);
    }

    private final class VariantScreen extends BedrockRealmPanelScreen {
        private final String kind;
        private final String id;

        VariantScreen(final String kind, final String id) {
            super("Pack variants");
            this.kind = kind;
            this.id = id;
        }

        @Override
        protected CompletableFuture<List<Row>> fetch() {
            final var manifest = BedrockRealmPacksScreen.this.manifests.get(this.id);
            final List<Row> rows = new ArrayList<>();
            rows.add(this.variant(-1, "Default"));
            for (int index = 0; index < manifest.subpacks().size(); index++)
                rows.add(this.variant(index, manifest.subpacks().get(index)));
            return CompletableFuture.completedFuture(List.copyOf(rows));
        }

        private Row variant(final int index, final String name) {
            return this.row(
                    Integer.toString(index),
                    name,
                    "",
                    new Control(
                            "Select",
                            true,
                            () ->
                                    this.mutate(
                                            () -> {
                                                final JsonObject next =
                                                        BedrockRealmPacksScreen.this.packs
                                                                .deepCopy();
                                                find(next, this.kind, this.id)
                                                        .addProperty("subpackIndex", index);
                                                return BedrockRealmPacksScreen.this.save(next);
                                            },
                                            () -> {
                                                BedrockRealmPacksScreen.this.changed.run();
                                                this.onClose();
                                                BedrockRealmPacksScreen.this.reload();
                                            })));
        }
    }

    private void move(final String kind, final String id) {
        final JsonObject next = this.packs.deepCopy();
        final JsonArray values = array(next, kind);
        values.asList()
                .sort(
                        Comparator.comparingLong(
                                value -> number(value.getAsJsonObject(), "position")));
        for (int i = 1; i < values.size(); i++) {
            if (id.equals(text(values.get(i).getAsJsonObject(), "packId"))) {
                final JsonElement previous = values.get(i - 1);
                values.set(i - 1, values.get(i));
                values.set(i, previous);
                break;
            }
        }
        this.mutate(() -> this.save(next), this.changed);
    }

    private CompletableFuture<JsonObject> save(final JsonObject next) {
        for (final String kind : List.of("resourcePacks", "behaviorPacks")) {
            final JsonArray values = array(next, kind);
            for (int i = 0; i < values.size(); i++)
                values.get(i).getAsJsonObject().addProperty("position", i);
        }
        return this.service.savePacks(array(next, "resourcePacks"), array(next, "behaviorPacks"));
    }

    private static JsonObject find(final JsonObject packs, final String kind, final String id) {
        return array(packs, kind).asList().stream()
                .filter(
                        value ->
                                value.isJsonObject()
                                        && id.equals(text(value.getAsJsonObject(), "packId")))
                .map(JsonElement::getAsJsonObject)
                .findFirst()
                .orElseThrow();
    }
}
