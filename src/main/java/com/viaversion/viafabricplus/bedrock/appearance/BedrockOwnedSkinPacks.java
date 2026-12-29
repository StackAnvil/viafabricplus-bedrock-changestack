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

package com.viaversion.viafabricplus.bedrock.appearance;

import net.pistonmaster.stackanvil.marketplace.MarketplaceCatalog;
import net.pistonmaster.stackanvil.marketplace.OwnedSkinPacks;
import net.pistonmaster.stackanvil.marketplace.OwnedSkinPacks.Item;
import com.google.gson.JsonObject;

import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Downloads account-owned classic packs through the native Store and receipt flow. */
public final class BedrockOwnedSkinPacks {
    private BedrockOwnedSkinPacks() {}

    public static CompletableFuture<List<Item>> list(final BedrockAuthManager account) {
        return OwnedSkinPacks.list(() -> account.getMinecraftSession().getUpToDate().getAuthorizationHeader());
    }

    public static CompletableFuture<BedrockClassicSkinPack> load(
            final BedrockAuthManager account, final Item selected) {
        return CompletableFuture.supplyAsync(
                        () -> {
                            try {
                                final var keys = BedrockMarketplaceAssets.accountKeys(account);
                                final byte[] key = keys.get(selected.packId());
                                if (key == null)
                                    throw new IOException(
                                            "This account has no content key for the selected skin"
                                                + " pack");
                                final JsonObject item =
                                        BedrockMarketplaceAssets.published(
                                                account, selected.productId());
                                OwnedSkinPacks.validatePublished(selected, item);
                                return BedrockMarketplaceAssets.decode(
                                        MarketplaceCatalog.download(item, "skinbinary"),
                                        selected.packId(),
                                        List.of(key));
                            } catch (Exception e) {
                                throw new CompletionException(e);
                            }
                        })
                .thenCompose(
                        pack -> BedrockClassicAssets.loadAccount(selected.name(), pack.files()))
                .thenApply(pack -> {
                    if (pack.skins().stream().anyMatch(skin -> !selected.packId().equals(skin.packId()) || skin.skinId().isBlank())) {
                        throw new CompletionException(new IOException("The downloaded skin pack has a different identity"));
                    }
                    return pack;
                });
    }
}
