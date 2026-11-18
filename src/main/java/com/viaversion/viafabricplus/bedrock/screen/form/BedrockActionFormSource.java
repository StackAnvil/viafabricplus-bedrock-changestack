/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import com.viaversion.viaversion.libs.gson.JsonElement;
import com.viaversion.viaversion.libs.gson.JsonObject;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import net.raphimc.viabedrock.api.resourcepack.ui.ServerFormUi;

/**
 * An action form resolved against its downloaded button images. Native forms publish {@code 'loading'} as a URL
 * button texture until its image downloads and keep it when the download fails, so authored loading indicators
 * stay visible for missing images.
 */
final class BedrockActionFormSource {
    private final ServerFormUi resolver;
    private final JsonObject form;
    private final Set<String> loaded = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean changed = new AtomicBoolean();

    BedrockActionFormSource(final ServerFormUi resolver, final JsonObject form, final Function<String, CompletableFuture<?>> loader) {
        this.resolver = resolver;
        this.form = form;
        if (!form.has("elements") || !form.get("elements").isJsonArray()) return;
        for (final JsonElement element : form.getAsJsonArray("elements")) {
            final String url = url(element);
            if (url == null) continue;
            loader.apply(url).thenRun(() -> {
                if (this.loaded.add(url)) this.changed.set(true);
            });
        }
    }

    JsonObject resolve() {
        return this.resolver.resolve(this.form, this.loaded::contains);
    }

    BedrockFormScene scene() {
        final JsonObject resolved = this.resolve();
        if (resolved == null) throw new IllegalArgumentException("Unsupported native form");
        return BedrockFormScene.parse(resolved.toString());
    }

    /** Returns true once after another image finished downloading. */
    boolean takeChanged() {
        return this.changed.getAndSet(false);
    }

    private static String url(final JsonElement element) {
        if (!element.isJsonObject() || !element.getAsJsonObject().has("image")
            || !element.getAsJsonObject().get("image").isJsonObject()) return null;
        final JsonObject image = element.getAsJsonObject().getAsJsonObject("image");
        if (!image.has("type") || !"url".equals(image.get("type").getAsString())
            || !image.has("data") || !image.get("data").isJsonPrimitive()) return null;
        final String url = image.get("data").getAsString();
        return url.isEmpty() ? null : url;
    }
}
