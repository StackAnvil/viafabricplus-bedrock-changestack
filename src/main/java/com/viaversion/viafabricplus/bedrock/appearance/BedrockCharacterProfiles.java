/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;

/** Reads the five Character Creator recipes saved to a Bedrock account. */
public final class BedrockCharacterProfiles {

    private static final URI PROFILES = URI.create("https://persona-secondary.franchise.minecraft-services.net/api/v1.0/appearance/retrieve"
        + "?profilenames=personaProfile1&profilenames=personaProfile2&profilenames=personaProfile3"
        + "&profilenames=personaProfile4&profilenames=personaProfile5&profilenames=personaProfile");
    private static final URI INVENTORY = URI.create("https://entitlements.mktpl.minecraft-services.net/api/v1.0/player/inventory?includeReceipt=true");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private BedrockCharacterProfiles() {
    }

    public static CompletableFuture<AccountWardrobe> load(final BedrockAuthManager account) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                final String authorization = account.getMinecraftSession().getUpToDate().getAuthorizationHeader();
                final HttpRequest profilesRequest = HttpRequest.newBuilder(PROFILES)
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", authorization)
                    .header("session-id", UUID.randomUUID().toString())
                    .header("Accept", "application/json")
                    .GET().build();
                final HttpRequest inventoryRequest = HttpRequest.newBuilder(INVENTORY)
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", authorization)
                    .header("Accept", "application/json")
                    .GET().build();
                return parse(send(profilesRequest), send(inventoryRequest));
            } catch (Exception e) {
                throw new IllegalStateException("Could not load Bedrock character profiles", e);
            }
        });
    }

    static AccountWardrobe parse(final JsonObject profiles, final JsonObject inventory) throws IOException {
        if (!profiles.has("result") || !profiles.get("result").isJsonArray()) {
            throw new IOException("Bedrock character profiles response has no slots");
        }
        final JsonArray result = array(profiles, "result");
        final List<Slot> slots = new ArrayList<>(5);
        for (int index = 0; index < 5; index++) {
            final String expectedName = "personaProfile" + (index + 1);
            JsonObject slot = null;
            for (final JsonElement element : result) {
                if (element.isJsonObject() && expectedName.equals(string(element.getAsJsonObject(), "slotname"))) {
                    slot = element.getAsJsonObject();
                    break;
                }
            }
            if (slot == null) {
                throw new IOException("Bedrock character slot " + (index + 1) + " is missing");
            }
            final JsonObject collection = object(slot, "personaCollection");
            final JsonArray pieces = array(collection, "universalApp");
            String arm = "";
            String skinColor = "";
            final List<String> pieceIds = new ArrayList<>();
            for (final JsonElement element : pieces) {
                if (!element.isJsonObject()) {
                    continue;
                }
                final JsonObject piece = element.getAsJsonObject();
                if (piece.has("skin")) {
                    arm = string(piece, "arm");
                    skinColor = string(piece, "skcol");
                } else if (piece.has("id")) {
                    pieceIds.add(string(piece, "id"));
                }
            }
            slots.add(new Slot(index + 1, arm, skinColor, List.copyOf(pieceIds), string(slot, "profileHash")));
        }
        final JsonObject accountInventory = object(object(inventory, "result"), "inventory");
        if (!accountInventory.has("entitlements") || !accountInventory.get("entitlements").isJsonArray()) {
            throw new IOException("Bedrock account inventory has no entitlements");
        }
        final List<Entitlement> entitlements = new ArrayList<>();
        for (final JsonElement element : array(accountInventory, "entitlements")) {
            if (element.isJsonObject()) {
                final JsonObject entitlement = element.getAsJsonObject();
                entitlements.add(new Entitlement(string(entitlement, "id"), string(entitlement, "packId"),
                    string(entitlement, "ownership")));
            }
        }
        return new AccountWardrobe(List.copyOf(slots), List.copyOf(entitlements));
    }

    private static JsonObject send(final HttpRequest request) throws IOException, InterruptedException {
        final HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IOException("Bedrock wardrobe request failed: HTTP " + response.statusCode());
        }
        try {
            return JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("Bedrock wardrobe returned invalid JSON", e);
        }
    }

    private static JsonObject object(final JsonObject parent, final String key) {
        return parent.has(key) && parent.get(key).isJsonObject() ? parent.getAsJsonObject(key) : new JsonObject();
    }

    private static JsonArray array(final JsonObject parent, final String key) {
        return parent.has(key) && parent.get(key).isJsonArray() ? parent.getAsJsonArray(key) : new JsonArray();
    }

    private static String string(final JsonObject parent, final String key) {
        return parent.has(key) && parent.get(key).isJsonPrimitive() ? parent.get(key).getAsString() : "";
    }

    public record AccountWardrobe(List<Slot> slots, List<Entitlement> entitlements) {
    }

    public record Slot(int number, String arm, String skinColor, List<String> pieceIds, String profileHash) {
        public boolean occupied() {
            return !this.pieceIds.isEmpty();
        }
    }

    public record Entitlement(String id, String packId, String ownership) {
    }

}
