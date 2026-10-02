package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.WardrobeItem;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockMarketplaceTransactionsTest {
    private static final UUID OFFER = UUID.randomUUID();
    private static final UUID PACK = UUID.randomUUID();

    @Test
    void constructsFreeClaimsAndPaidPurchasesWithTheConfirmedPrice() throws Exception {
        for (final int price : List.of(0, 120)) {
            final var item = item(price, false, true);
            final UUID correlation = UUID.randomUUID();
            final var request = BedrockMarketplaceTransactions.purchaseRequest(item, published(price), correlation);
            assertEquals(item.id(), request.get("OfferId").getAsString());
            assertEquals("", request.get("StoreId").getAsString());
            assertEquals(Integer.toString(price), request.getAsJsonObject("VirtualCurrency").get("Amount").getAsString());
            assertEquals("Minecoin", request.getAsJsonObject("VirtualCurrency").get("Type").getAsString());
            assertEquals(correlation.toString(), request.getAsJsonObject("CustomTags").get("CorrelationId").getAsString());
        }
    }

    @Test
    void rejectsChangedPricesUnownedUnknownPricesAndAlreadyOwnedOffers() {
        for (final int price : List.of(-1, 0, 121)) {
            assertThrows(IOException.class, () -> BedrockMarketplaceTransactions.purchaseRequest(
                item(price, false, true), published(120), UUID.randomUUID()));
        }
        assertThrows(IOException.class, () -> BedrockMarketplaceTransactions.purchaseRequest(
            item(120, true, true), published(120), UUID.randomUUID()));
        final var fractional = published(120);
        fractional.getAsJsonObject("DisplayProperties").addProperty("price", 120.5);
        assertThrows(IOException.class, () -> BedrockMarketplaceTransactions.purchaseRequest(
            item(120, false, true), fractional, UUID.randomUUID()));
    }

    @Test
    void rejectsDifferentProductsPackIdentitiesAndContentTypes() {
        final var changedId = published(0);
        changedId.addProperty("Id", UUID.randomUUID().toString());
        final var changedType = published(0);
        changedType.addProperty("ContentType", "SkinPack");
        final var changedPack = published(0);
        changedPack.getAsJsonObject("DisplayProperties").getAsJsonArray("packIdentity")
            .get(0).getAsJsonObject().addProperty("uuid", UUID.randomUUID().toString());
        for (final var metadata : List.of(changedId, changedType, changedPack, new JsonObject())) {
            assertThrows(IOException.class, () -> BedrockMarketplaceTransactions.purchaseRequest(
                item(0, false, true), metadata, UUID.randomUUID()));
        }
    }

    @Test
    void validatesThePurchasedOfferAndTransactionIds() throws Exception {
        final var response = result(OFFER.toString(), "29");
        BedrockMarketplaceTransactions.validatePurchase(item(0, false, true), response);
        for (final var invalid : List.of(result(UUID.randomUUID().toString(), UUID.randomUUID().toString()),
                result(OFFER.toString(), " "), new JsonObject())) {
            assertThrows(IOException.class, () -> BedrockMarketplaceTransactions.validatePurchase(item(0, false, true), invalid));
        }
        response.getAsJsonObject("result").getAsJsonArray("transactionIds").remove(0);
        assertThrows(IOException.class, () -> BedrockMarketplaceTransactions.validatePurchase(item(0, false, true), response));
    }

    @Test
    void requiresAcquisitionBeforeRecipeMutationsButAllowsRemoval() throws Exception {
        final var slot = BedrockPersonaProfileTest.starterSlot(BedrockCharacterProfiles.Starter.STEVE);
        final var settings = JsonParser.parseString("""
            {"version":"0.1.0","personaCollection":{"universalApp":[
             {"lastUsedPersonaSlot":"persona_profile_persona1"}]}}
            """).getAsJsonObject();
        final var wardrobe = new BedrockCharacterProfiles.AccountWardrobe(List.of(slot), 1, 1, settings);
        for (final int price : List.of(0, 120)) {
            final var locked = item(price, false, true);
            assertFalse(locked.canEquip());
            assertThrows(IOException.class, () -> BedrockCharacterProfiles.pieceChangeRequest(wardrobe, 1, List.of(locked), locked, false));
            assertThrows(IOException.class, () -> BedrockCharacterProfiles.limbChangeRequest(wardrobe, 1, List.of(locked), locked, BedrockLimbSide.BOTH, false));
            assertThrows(IOException.class, () -> BedrockCharacterProfiles.emoteChangeRequest(wardrobe, 1, List.of(locked), locked, 0, false));
            assertThrows(IOException.class, () -> BedrockCharacterProfiles.capeChangeRequest(wardrobe, 1, List.of(locked), locked, false));
        }
        final var locked = item(120, false, true);
        slot.profile().getAsJsonObject("personaCollection").getAsJsonArray("universalApp")
            .add(JsonParser.parseString("{\"id\":\"" + PACK + "\"}"));
        assertDoesNotThrow(() -> BedrockCharacterProfiles.pieceChangeRequest(wardrobe, 1, List.of(locked), locked, true));
        assertTrue(item(0, false, false).canEquip());
        assertTrue(item(120, true, true).canEquip());
    }

    private static WardrobeItem item(final int price, final boolean owned, final boolean requiresRedeem) {
        return new WardrobeItem(OFFER.toString(), "Item", "persona_hair", "", PACK.toString(), owned, price, requiresRedeem);
    }

    private static JsonObject published(final int price) {
        final JsonObject metadata = new JsonObject();
        metadata.addProperty("Id", OFFER.toString());
        metadata.addProperty("ContentType", "PersonaDurable");
        final var properties = JsonParser.parseString("{\"packIdentity\":[{\"type\":\"persona_piece\",\"uuid\":\"" + PACK + "\"}]}").getAsJsonObject();
        properties.addProperty("price", price);
        metadata.add("DisplayProperties", properties);
        return metadata;
    }

    private static JsonObject result(final String offer, final String transaction) {
        return JsonParser.parseString("{\"result\":{\"offerId\":\"" + offer
            + "\",\"transactionIds\":[\"" + transaction + "\"]}}").getAsJsonObject();
    }
}
