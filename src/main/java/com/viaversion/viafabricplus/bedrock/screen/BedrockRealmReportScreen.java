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

import com.viaversion.viafabricplus.bedrock.features.realms.BedrockRealmStories;

import java.util.List;
import java.util.concurrent.CompletableFuture;

final class BedrockRealmReportScreen extends BedrockRealmPanelScreen {
    private final BedrockRealmStories stories;
    private final String root;
    private final String author;
    private final String comment;

    BedrockRealmReportScreen(
            final BedrockRealmStories stories,
            final String root,
            final String author,
            final String comment) {
        super(comment.isBlank() ? "Report story" : "Report comment");
        this.stories = stories;
        this.root = root;
        this.author = author;
        this.comment = comment;
    }

    @Override
    protected CompletableFuture<List<Row>> fetch() {
        return CompletableFuture.completedFuture(
                List.of(
                        this.row(
                                "owner",
                                "Report to Realm owner",
                                "The Realm's moderators can review this content.",
                                new Control("Report", true, () -> this.reason(false))),
                        this.row(
                                "xbox",
                                "Report to Xbox",
                                "Xbox moderators can review this content.",
                                new Control(
                                        "Report",
                                        this.author.matches("[0-9]{1,20}"),
                                        () -> this.reason(true)))));
    }

    private void reason(final boolean xbox) {
        new BedrockRealmValueScreen(
                        xbox ? "Report to Xbox" : "Report to Realm owner",
                        "",
                        "Describe why you are reporting this content",
                        1000,
                        value -> !value.isBlank(),
                        value ->
                                this.stories.report(
                                        this.root, this.author, value, xbox, this.comment),
                        this::onClose)
                .open(this);
    }
}
