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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.bedrock.features.realms.BedrockRealmStories;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

final class BedrockRealmModerationScreen extends BedrockRealmPanelScreen {
    private final BedrockRealmStories stories;
    private final Runnable changed;

    BedrockRealmModerationScreen(final BedrockRealmStories stories, final Runnable changed) {
        super("Moderate stories");
        this.stories = stories;
        this.changed = changed;
    }

    @Override
    protected CompletableFuture<List<Row>> fetch() {
        return this.stories
                .reports()
                .thenApply(
                        response -> {
                            final List<Row> rows = new ArrayList<>();
                            for (final JsonElement value : array(response, "reportedItems")) {
                                if (!value.isJsonObject()) continue;
                                final JsonObject report = value.getAsJsonObject();
                                final String id = text(report, "reportId");
                                final String content = text(report, "contentId");
                                if (id.isBlank()) continue;
                                final String reason =
                                        array(report, "reports").asList().stream()
                                                .filter(JsonElement::isJsonObject)
                                                .map(JsonElement::getAsJsonObject)
                                                .map(item -> text(item, "textReason"))
                                                .filter(reasonText -> !reasonText.isBlank())
                                                .distinct()
                                                .collect(Collectors.joining(", "));
                                rows.add(
                                        this.row(
                                                id,
                                                reason.isBlank() ? "Reported content" : reason,
                                                content,
                                                new Control(
                                                        "Dismiss",
                                                        true,
                                                        () ->
                                                                this.mutate(
                                                                        () ->
                                                                                this.stories
                                                                                        .dismissReport(
                                                                                                id,
                                                                                                false),
                                                                        this.changed)),
                                                new Control(
                                                        "Delete content",
                                                        true,
                                                        () ->
                                                                this.confirm(
                                                                        "Delete reported content?",
                                                                        "This content and its comments will be removed.",
                                                                        () ->
                                                                                this.delete(content)
                                                                                        .thenCompose(
                                                                                                _ ->
                                                                                                        this
                                                                                                                .stories
                                                                                                                .dismissReport(
                                                                                                                        id,
                                                                                                                        true)),
                                                                        this.changed))));
                            }
                            return List.copyOf(rows);
                        });
    }

    private CompletableFuture<JsonObject> delete(final String content) {
        final String root =
                content.startsWith("comments.xboxlive.com/")
                        ? content.substring("comments.xboxlive.com/".length())
                        : content;
        if (root.contains("/comments/")) {
            final int index = root.lastIndexOf("/comments/");
            return this.stories.deleteComment(
                    root.substring(0, index), root.substring(index + "/comments/".length()));
        }
        if (root.contains("/posts/")) return this.stories.deleteStory(root);
        return CompletableFuture.failedFuture(
                new IllegalArgumentException("Invalid reported content"));
    }
}
