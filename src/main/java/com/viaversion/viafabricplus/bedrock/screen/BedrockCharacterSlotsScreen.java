/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.screen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAppearanceStore;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAppearanceStore.Selection;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockEmotes;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.AccountWardrobe;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.Category;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.ColorTarget;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.Height;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.Slot;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.Starter;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.WardrobeItem;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockLimbSide;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockMarketplaceTransactions;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockSkinChange;
import com.viaversion.viafabricplus.bedrock.visual.BedrockImageCache;
import com.viaversion.viafabricplus.screen.base.VFPScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;
import org.jspecify.annotations.NonNull;

/** Browses the saved Character Creator recipes and owned persona pieces for the signed-in account. */
public final class BedrockCharacterSlotsScreen extends VFPScreen {

    public static final Component TITLE = Component.translatable("screen.viafabricplus.bedrock_character_slots");

    private enum View {
        SLOTS, WARDROBE, SIZE, COLORS, PRESETS
    }

    private AccountWardrobe wardrobe;
    private List<WardrobeItem> items;
    private Category category = Category.HAIRS;
    private BedrockLimbSide limbSide = BedrockLimbSide.BOTH;
    private final Button[] limbSideButtons = new Button[BedrockLimbSide.values().length];
    private Category loadedCategory;
    private String activeAvatar;
    private long avatarRequest;
    private long colorRequest;
    private ColorContext colorContext;
    private List<ColorTarget> availableColors = List.of();
    private boolean colorsLoading;
    private View view = View.SLOTS;
    private View colorOrigin = View.SLOTS;
    private ColorTarget colorTarget = ColorTarget.SKIN;
    private final List<ColorSwatch> colorSwatches = new ArrayList<>();
    private int selectedColor;
    private int selectedSlot;
    private int selectedItem;
    private int selectedEmoteSlot;
    private int itemPage;
    private boolean loading;
    private Component purchaseStatus;
    private boolean failed;
    private boolean itemsFailed;
    private boolean itemsLoading;
    private boolean saving;
    private boolean acquiring;
    private boolean acquisitionFailed;
    private boolean selectionFailed;
    private boolean editFailed;
    private boolean modelFailed;
    private boolean liveFailed;
    private int liveRequestGeneration;
    private boolean characterSelected;
    private boolean confirmDelete;
    private final Button[] slotButtons = new Button[5];
    private final Button[] presetButtons = new Button[Starter.values().length];
    private final Button[] categoryButtons = new Button[Category.values().length];
    private final Button[] emoteSlotButtons = new Button[4];
    private final Button[] heightButtons = new Button[Height.values().length];
    private final Button[] armSizeButtons = new Button[2];
    private CycleButton<Category> compactCategory;
    private Button slotsTab;
    private Button wardrobeTab;
    private Button sizeTab;
    private Button previousItem;
    private Button resetLimb;
    private Button nextItem;
    private Button useSlot;
    private Button deleteSlot;
    private Button editPiece;
    private Button previewEmote;
    private Button colorButton;
    private Button colorChannelButton;
    private Button refreshButton;
    private Button presetBackButton;

    public BedrockCharacterSlotsScreen() {
        super(TITLE, true);
    }

    public BedrockCharacterSlotsScreen(final Category category) {
        this();
        this.category = category;
        this.view = View.WARDROBE;
    }

    private BedrockMinecoinWallet wallet;

    @Override
    public void tick() {
        super.tick();
        this.wallet.tick();
    }

    @Override
    protected void init() {
        super.init();
        this.wallet = new BedrockMinecoinWallet(this);
        this.wallet.buttons().forEach(this::addRenderableWidget);
        final int left = this.width / 2 - 150;
        final int top = this.contentTop();
        this.slotsTab = this.addRenderableWidget(Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.slots"),
            _ -> this.changeView(View.SLOTS)).bounds(left, top, 96, 20).build());
        this.wardrobeTab = this.addRenderableWidget(Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.wardrobe"),
            _ -> this.changeView(View.WARDROBE)).bounds(left + 102, top, 96, 20).build());
        this.sizeTab = this.addRenderableWidget(Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.size"),
            _ -> this.changeView(View.SIZE)).bounds(left + 204, top, 96, 20).build());
        for (int index = 0; index < 5; index++) {
            final int slot = index;
            this.slotButtons[index] = this.addRenderableWidget(Button.builder(
                Component.translatable("bedrock_character_slots.viafabricplus.slot", index + 1),
                _ -> {
                    this.selectedSlot = slot;
                    this.selectionFailed = false;
                    this.confirmDelete = false;
                    this.updateControls();
                }).bounds(left + index * 61, top + 24, 56, 20).build());
        }
        final Starter[] starters = Starter.values();
        for (int index = 0; index < starters.length; index++) {
            final Starter starter = starters[index];
            this.presetButtons[index] = this.addRenderableWidget(Button.builder(Component.literal(starter.label()),
                _ -> this.createCharacter(false, starter))
                .bounds(left + index % 3 * 102, top + 92 + index / 3 * 36, 96, 26).build());
        }
        final Category[] categories = Category.values();
        for (int index = 0; index < categories.length; index++) {
            final Category option = categories[index];
            this.categoryButtons[index] = this.addRenderableWidget(Button.builder(Component.literal(option.label()),
                _ -> this.selectCategory(option)).bounds(this.wardrobeLeft(), top + 52 + index * 19, this.categoryWidth(), 18).build());
        }
        this.compactCategory = this.addRenderableWidget(CycleButton.builder(
            (Category value) -> Component.literal(value.label()), this.category)
            .withValues(Category.values()).displayOnlyValue()
            .create(this.wardrobeLeft(), top + 52, this.categoryWidth(), 20, Component.translatable("bedrock_character_slots.viafabricplus.wardrobe"),
                (_, value) -> this.selectCategory(value)));
        final boolean inlineWheel = this.compactDetails()
            || this.contentTop() + 332 > this.height - FOOTER_HEIGHT;
        final int wheelLeft = this.gridLeft() + this.gridWidth() + (inlineWheel ? 16 : 22);
        final int wheelTop = this.limbControlsTop();
        final int wheelButtonWidth = inlineWheel
            ? Math.min(32, (this.width - wheelLeft - this.wardrobeLeft() - 12) / 4) : 44;
        final int[] wheelX = {52, 104, 52, 0};
        final int[] wheelY = {0, 25, 50, 25};
        for (int index = 0; index < this.emoteSlotButtons.length; index++) {
            final int slot = index;
            this.emoteSlotButtons[index] = this.addRenderableWidget(Button.builder(Component.literal(Integer.toString(index + 1)),
                _ -> {
                    this.selectedEmoteSlot = slot;
                    this.updateControls();
                }).bounds(wheelLeft + (inlineWheel ? index * (wheelButtonWidth + 4) : wheelX[index]),
                    wheelTop + (inlineWheel ? 0 : wheelY[index]), wheelButtonWidth, 20).build());
        }
        for (final BedrockLimbSide side : BedrockLimbSide.values()) {
            this.limbSideButtons[side.ordinal()] = this.addRenderableWidget(Button.builder(
                Component.translatable("bedrock_character_slots.viafabricplus.limb_" + side.name().toLowerCase(Locale.ROOT)),
                _ -> {
                    this.limbSide = side;
                    this.updateControls();
                })
                .bounds(this.gridLeft() + this.gridWidth() + 16 + side.ordinal() * (this.limbButtonWidth() + 4), this.limbControlsTop(), this.limbButtonWidth(), 20).build());
        }
        final Height[] heights = Height.values();
        for (int index = 0; index < heights.length; index++) {
            final Height height = heights[index];
            this.heightButtons[index] = this.addRenderableWidget(Button.builder(Component.literal(height.label()),
                _ -> this.changeHeight(height)).bounds(left + index * 76, top + 75, 70, 20).build());
        }
        this.armSizeButtons[0] = this.addRenderableWidget(Button.builder(
            Component.translatable("bedrock_character_slots.viafabricplus.narrow"),
            _ -> this.changeArmSize("slim")).bounds(left, top + 137, 146, 20).build());
        this.armSizeButtons[1] = this.addRenderableWidget(Button.builder(
            Component.translatable("bedrock_character_slots.viafabricplus.wide"),
            _ -> this.changeArmSize("wide")).bounds(left + 154, top + 137, 146, 20).build());
        this.previousItem = Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.previous"),
            _ -> this.changePage(-1)).build();
        this.nextItem = Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.next"),
            _ -> this.changePage(1)).build();
        this.useSlot = Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.use_slot"),
            _ -> this.useSelectedSlot()).build();
        this.deleteSlot = Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.delete"),
            _ -> this.deleteSelectedSlot()).build();
        this.editPiece = Button.builder(Component.empty(), _ -> this.changePiece()).build();
        this.resetLimb = Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.default_limb"),
            _ -> this.resetLimb()).build();
        this.previewEmote = Button.builder(Component.translatable("bedrock_emote.viafabricplus.preview"),
            _ -> new BedrockEmotePreviewScreen(this.items.get(this.selectedItem)).open(this)).build();
        this.colorButton = Button.builder(Component.empty(), _ -> this.toggleColors()).build();
        this.colorChannelButton = this.addRenderableWidget(Button.builder(Component.empty(), _ -> this.nextColorChannel())
            .bounds(left + 154, top + 52, 146, 20).build());
        this.refreshButton = Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.refresh"),
            _ -> this.refresh()).build();
        this.presetBackButton = Button.builder(Component.translatable("bedrock_character_slots.viafabricplus.back"),
            _ -> this.changeView(View.SLOTS)).build();
        this.addFooter(this.previousItem, this.nextItem, this.useSlot, this.deleteSlot, this.editPiece, this.resetLimb,
            this.colorButton, this.refreshButton, this.presetBackButton, this.previewEmote);
        if (this.items != null && !this.items.isEmpty()) {
            this.selectedItem = Math.clamp(this.selectedItem, 0, this.items.size() - 1);
            this.itemPage = this.selectedItem / this.pageSize();
        }
        this.colorSwatches.clear();
        int swatchCount = 0;
        for (final ColorTarget target : ColorTarget.values()) {
            swatchCount = Math.max(swatchCount, target.palette().size());
        }
        for (int index = 0; index < swatchCount; index++) {
            this.colorSwatches.add(this.addRenderableWidget(new ColorSwatch(index)));
        }
        this.updateControls();
        if (this.wardrobe == null && !this.loading) {
            this.refresh();
        }
    }

    @Override
    public void renderTitle(final GuiGraphicsExtractor graphics) {
        super.renderTitle(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, 32, -1);
    }

    @Override
    public void extractRenderState(final @NonNull GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        final int left = this.width / 2 - 150;
        final int top = this.contentTop() + 52;
        if (this.purchaseStatus != null) {
            graphics.centeredText(this.font, this.purchaseStatus, this.width / 2, this.contentTop() - 12, ACCENT_COLOR);
        }
        if (this.loading && this.wardrobe == null) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.loading"), left, top, ACCENT_COLOR);
            return;
        }
        if (this.wardrobe == null) {
            graphics.textWithWordWrap(this.font, Component.translatable(this.failed
                ? "bedrock_character_slots.viafabricplus.failed" : "bedrock_character_slots.viafabricplus.sign_in"),
                left, top, 300, ACCENT_COLOR);
            return;
        }
        if (this.view == View.COLORS) {
            this.renderColors(graphics, left, this.contentTop() + 8);
            return;
        }
        if (this.view == View.PRESETS) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.choose_starter"),
                left, top, 300, ACCENT_COLOR);
            for (int index = 0; index < Starter.values().length; index++) {
                final int x = left + index % 3 * 102;
                final int y = top + 76 + index / 3 * 36;
                graphics.fill(x, y, x + 96, y + 10,
                    (int) Long.parseLong(Starter.values()[index].skinColor().substring(1), 16));
            }
            if (this.selectionFailed) {
                graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.select_failed"),
                    left, top + 210, 300, ACCENT_COLOR);
            }
            return;
        }
        if (this.view == View.WARDROBE) {
            this.renderWardrobe(graphics, left, top);
            return;
        }
        if (this.view == View.SIZE) {
            this.renderSize(graphics, left, top);
            return;
        }
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.selected", slot.number()),
            left, top, -1);
        graphics.text(this.font, Component.translatable(slot.occupied()
            ? "bedrock_character_slots.viafabricplus.saved" : "bedrock_character_slots.viafabricplus.empty"),
            left, top + 16, -1);
        if (slot.occupied()) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.pieces", slot.pieceIds().size()),
                left, top + 32, -1);
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.arms", slot.arm()),
                left, top + 48, -1);
        }
        if (this.saving) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.saving"),
                left, top + 64, ACCENT_COLOR);
        } else if (this.modelFailed) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.model_failed"),
                left, top + 64, 300, ACCENT_COLOR);
        } else if (this.liveFailed) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.live_failed"),
                left, top + 64, 300, ACCENT_COLOR);
        } else if (this.selectionFailed) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.select_failed"),
                left, top + 64, 300, ACCENT_COLOR);
        } else if (this.wardrobe.activeSlot() == slot.number()) {
            graphics.text(this.font, Component.translatable(this.characterSelected
                ? "bedrock_character_slots.viafabricplus.world_active" : "bedrock_character_slots.viafabricplus.active"),
                left, top + 64, ACCENT_COLOR);
        }
        if (this.wardrobe.activeSlot() == slot.number() && this.activeAvatar != null) {
            BedrockImageCache.drawEncoded(graphics, slot.profileHash(), this.activeAvatar,
                left + 188, top, 108, 144);
        }
        graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.recipe_notice"),
            left, top + 160, 300, ACCENT_COLOR);
    }

    private int contentTop() {
        return CONTENT_TOP;
    }

    private boolean compactDetails() {
        return this.height < this.contentTop() + 52 + 228;
    }

    private boolean compactCategories() {
        return this.contentTop() + 52 + Category.values().length * 19 > this.height - FOOTER_HEIGHT;
    }

    private int limbControlsTop() {
        return Math.min(this.contentTop() + 250, this.height - FOOTER_HEIGHT - 32);
    }

    private int wardrobeLeft() {
        return Math.max(12, (this.width - 1000) / 2);
    }

    private int categoryWidth() {
        return Math.min(112, Math.max(72, this.width - 240));
    }

    private int gridLeft() {
        return this.wardrobeLeft() + this.categoryWidth() + 8;
    }

    private int limbButtonWidth() {
        final int available = this.width - this.gridLeft() - this.gridWidth() - 16 - this.wardrobeLeft();
        return Math.min(48, (available - 8) / 3);
    }

    private int gridWidth() {
        return Math.max(70, Math.min(420, this.width - this.gridLeft() - 272));
    }

    private int gridTop() {
        return this.contentTop() + 75;
    }

    private int gridColumns() {
        return Math.max(1, this.gridWidth() / 70);
    }

    private int pageSize() {
        return this.gridColumns() * Math.max(1, (this.height - FOOTER_HEIGHT - this.gridTop() - 12) / 72);
    }

    private void renderWardrobe(final GuiGraphicsExtractor graphics, final int left, final int top) {
        final int gridLeft = this.gridLeft();
        final int gridTop = this.gridTop();
        if (this.items == null) {
            graphics.textWithWordWrap(this.font, Component.translatable(this.itemsFailed
                ? "bedrock_character_slots.viafabricplus.items_failed" : "bedrock_character_slots.viafabricplus.items_loading"),
                gridLeft, top, this.gridWidth(), ACCENT_COLOR);
            return;
        }
        if (!this.compactCategories()) {
            graphics.text(this.font, Component.literal(this.category.label() + " (" + this.items.size() + ")"), gridLeft, top, -1);
        }
        if (this.items.isEmpty()) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.no_pieces"),
                gridLeft, gridTop, this.gridWidth(), ACCENT_COLOR);
            return;
        }
        final int pageSize = this.pageSize();
        final int pages = (this.items.size() + pageSize - 1) / pageSize;
        graphics.text(this.font, Component.literal((this.itemPage + 1) + " / " + pages),
            gridLeft + this.gridWidth() - 42, top, ACCENT_COLOR);
        for (int index = this.itemPage * pageSize; index < Math.min(this.items.size(), (this.itemPage + 1) * pageSize); index++) {
            final WardrobeItem item = this.items.get(index);
            final int offset = index - this.itemPage * pageSize;
            final int x = gridLeft + offset % this.gridColumns() * 70;
            final int y = gridTop + offset / this.gridColumns() * 72;
            final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
            final int border = index == this.selectedItem ? 0xFFFFFFFF
                : this.isEquipped(item, slot) ? 0xFF67C878 : this.isSaved(item) ? 0xFF719ED2 : 0xFF646464;
            graphics.fill(x, y, x + 64, y + 64, border);
            graphics.fill(x + 2, y + 2, x + 62, y + 62, 0xFF202428);
            BedrockImageCache.drawRemote(graphics, item.thumbnailUrl(), x + 4, y + 4, 56, 56);
        }
        final WardrobeItem item = this.items.get(this.selectedItem);
        final int detailLeft = gridLeft + this.gridWidth() + 16;
        final int detailWidth = Math.max(120, this.width - detailLeft - this.wardrobeLeft());
        final boolean compact = this.compactDetails();
        final boolean showAvatar = !compact && this.wardrobe.activeSlot() == this.selectedSlot + 1
            && this.activeAvatar != null && detailWidth >= 220;
        final int statusLeft = compact ? detailLeft + 40 : detailLeft;
        final int statusTop = top + (compact ? 32 : 152);
        final int statusWidth = compact ? detailWidth - 40 : showAvatar ? detailWidth - 116 : detailWidth;
        graphics.textWithWordWrap(this.font, Component.literal(item.name()), detailLeft, top, detailWidth, -1);
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.item_number",
            this.selectedItem + 1, this.items.size()), detailLeft, top + (compact ? 16 : 28), ACCENT_COLOR);
        final int thumbnailSize = compact ? 32 : 80;
        BedrockImageCache.drawRemote(graphics, item.thumbnailUrl(), detailLeft, top + (compact ? 32 : 44), thumbnailSize, thumbnailSize);
        if (!compact) {
            graphics.textWithWordWrap(this.font, Component.literal(item.type().replace("persona_", "").replace('_', ' ')),
                detailLeft + 88, top + 44, Math.max(32, statusWidth - 88), ACCENT_COLOR);
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.selected", this.selectedSlot + 1),
                detailLeft, top + 136, -1);
        }
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        if (this.saving) {
            graphics.textWithWordWrap(this.font, Component.translatable(this.acquiring ? "bedrock_character_slots.viafabricplus.acquiring"
                    : "bedrock_character_slots.viafabricplus.saving_piece"),
                statusLeft, statusTop, statusWidth, ACCENT_COLOR);
        } else if (this.acquisitionFailed) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.acquire_failed"),
                statusLeft, statusTop, statusWidth, ACCENT_COLOR);
        } else if (this.editFailed) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.edit_failed"),
                statusLeft, statusTop, statusWidth, ACCENT_COLOR);
        } else if (this.isEquippedHere(item, slot)) {
            final Component status = this.category == Category.EMOTES
                ? Component.translatable("bedrock_character_slots.viafabricplus.emote_equipped", this.selectedEmoteSlot + 1)
                : Component.translatable("bedrock_character_slots.viafabricplus.equipped");
            graphics.textWithWordWrap(this.font, status, statusLeft, statusTop, statusWidth, ACCENT_COLOR);
        } else if (!item.canEquip()) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.piece_locked"),
                statusLeft, statusTop, statusWidth, ACCENT_COLOR);
        } else if (this.isSaved(item)) {
            graphics.textWithWordWrap(this.font, Component.translatable(this.category == Category.EMOTES
                    ? "bedrock_character_slots.viafabricplus.emote_available"
                    : this.category == Category.CAPES ? "bedrock_character_slots.viafabricplus.cape_available"
                        : "bedrock_character_slots.viafabricplus.saved_piece"),
                statusLeft, statusTop, statusWidth, ACCENT_COLOR);
        } else {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.piece_available"),
                statusLeft, statusTop, statusWidth, ACCENT_COLOR);
        }
        if (showAvatar) {
            BedrockImageCache.drawEncoded(graphics, slot.profileHash(), this.activeAvatar,
                detailLeft + detailWidth - 110, top + 44, 108, 144);
        }
        if (this.category == Category.EMOTES && !compact) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.emote_wheel",
                    this.selectedEmoteSlot + 1),
                detailLeft, this.emoteSlotButtons[0].getY() - 14, -1);
        }
    }

    private void renderSize(final GuiGraphicsExtractor graphics, final int left, final int top) {
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        if (!slot.occupied()) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.empty"),
                left, top, ACCENT_COLOR);
            return;
        }
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.height"), left, top, -1);
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.selected", slot.number()),
            left + 170, top, ACCENT_COLOR);
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.arm_size"),
            left, top + 62, -1);
        final String height = BedrockCharacterProfiles.height(slot).map(Height::label).orElse("?");
        final Component armSize = "slim".equals(slot.arm())
            ? Component.translatable("bedrock_character_slots.viafabricplus.narrow")
            : "wide".equals(slot.arm()) ? Component.translatable("bedrock_character_slots.viafabricplus.wide")
                : Component.literal("?");
        graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.current_size",
            height, armSize), left, top + 116, ACCENT_COLOR);
        if (this.saving) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.saving_piece"),
                left, top + 138, ACCENT_COLOR);
        } else if (this.editFailed) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.edit_failed"),
                left, top + 138, 300, ACCENT_COLOR);
        } else if (slot.occupied() && BedrockCharacterProfiles.height(slot).isEmpty()) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.unknown_height"),
                left, top + 138, 300, ACCENT_COLOR);
        }
        if (this.wardrobe.activeSlot() == slot.number() && this.activeAvatar != null) {
            BedrockImageCache.drawEncoded(graphics, slot.profileHash(), this.activeAvatar,
                left + 188, top + 180, 108, 144);
        }
    }

    private void renderColors(final GuiGraphicsExtractor graphics, final int left, final int top) {
        graphics.text(this.font, Component.translatable(this.colorLabel()),
            left, top, -1);
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        if (!this.colorChannelButton.visible) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.selected", slot.number()),
                left + 158, top, ACCENT_COLOR);
        }
        if (this.wardrobe.activeSlot() == slot.number() && this.activeAvatar != null
            && left + 428 <= this.width - 10) {
            BedrockImageCache.drawEncoded(graphics, slot.profileHash(), this.activeAvatar,
                left + 320, top + 18, 108, 144);
        }
        final List<String> colors = this.palette();
        graphics.text(this.font, this.selectedColor >= 0 ? Component.literal(colors.get(this.selectedColor))
            : Component.translatable("bedrock_character_slots.viafabricplus.choose_color"),
            left, this.colorGridBottom() + 8, ACCENT_COLOR);
        if (this.saving) {
            graphics.text(this.font, Component.translatable("bedrock_character_slots.viafabricplus.saving_piece"),
                left, this.colorGridBottom() + 24, ACCENT_COLOR);
        } else if (this.editFailed) {
            graphics.textWithWordWrap(this.font, Component.translatable("bedrock_character_slots.viafabricplus.edit_failed"),
                left, this.colorGridBottom() + 24, 300, ACCENT_COLOR);
        }
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (this.view == View.WARDROBE && !this.saving && this.items != null && !this.items.isEmpty()
            && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            final int column = ((int) event.x() - this.gridLeft()) / 70;
            final int row = ((int) event.y() - this.gridTop()) / 72;
            if (event.x() >= this.gridLeft() && event.y() >= this.gridTop()
                && column >= 0 && column < this.gridColumns() && row >= 0
                && row < this.pageSize() / this.gridColumns()
                && (int) event.x() - this.gridLeft() - column * 70 < 64
                && (int) event.y() - this.gridTop() - row * 72 < 64) {
                final int index = this.itemPage * this.pageSize() + row * this.gridColumns() + column;
                if (index < this.items.size()) {
                    this.selectedItem = index;
                    this.editFailed = false;
                    this.acquisitionFailed = false;
                    this.updateControls();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private int colorGridTop() {
        return this.contentTop() + 32;
    }

    private int colorRowHeight() {
        final int rows = Math.max(1, (this.palette().size() + 5) / 6);
        return Math.max(8, Math.min(30, (this.height - FOOTER_HEIGHT - this.colorGridTop() - 32) / rows - 4));
    }

    private int colorGridBottom() {
        return this.colorGridTop() + (this.palette().size() + 5) / 6 * (this.colorRowHeight() + 4) - 4;
    }

    private void updateColorSwatches() {
        final List<String> colors = this.palette();
        final int rowHeight = this.colorRowHeight();
        for (final ColorSwatch swatch : this.colorSwatches) {
            swatch.visible = this.view == View.COLORS && this.wardrobe != null && swatch.index < colors.size();
            swatch.active = !this.saving && !this.loading;
            if (swatch.index < colors.size()) {
                swatch.setRectangle(42, rowHeight, this.width / 2 - 150 + swatch.index % 6 * 48,
                    this.colorGridTop() + swatch.index / 6 * (rowHeight + 4));
                swatch.setMessage(Component.literal(colors.get(swatch.index)));
                swatch.setTooltip(Tooltip.create(swatch.getMessage()));
            }
        }
        this.colorChannelButton.setY(this.contentTop() + 8);
    }

    private final class ColorSwatch extends AbstractButton {

        private final int index;

        private ColorSwatch(final int index) {
            super(0, 0, 42, 30, Component.empty());
            this.index = index;
        }

        @Override
        public void onPress(final InputWithModifiers event) {
            BedrockCharacterSlotsScreen.this.selectedColor = this.index;
            BedrockCharacterSlotsScreen.this.updateControls();
        }

        @Override
        protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
            final int border = this.index == BedrockCharacterSlotsScreen.this.selectedColor ? 0xFFFFFFFF
                : this.isHoveredOrFocused() ? ACCENT_COLOR : 0xFF555555;
            graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), border);
            graphics.fill(this.getX() + 2, this.getY() + 2, this.getRight() - 2, this.getBottom() - 2,
                (int) Long.parseLong(this.getMessage().getString().substring(1), 16));
        }

        @Override
        protected void updateWidgetNarration(final NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private List<String> palette() {
        return this.colorTarget.palette();
    }

    private String colorLabel() {
        return colorLabel(this.colorTarget);
    }

    private static String colorLabel(final ColorTarget target) {
        return switch (target) {
            case SKIN -> "bedrock_character_slots.viafabricplus.skin_tone";
            case HAIR -> "bedrock_character_slots.viafabricplus.hair_color";
            case FACIAL_HAIR -> "bedrock_character_slots.viafabricplus.facial_hair_color";
            case IRIS -> "bedrock_character_slots.viafabricplus.iris_color";
            case EYEBROWS -> "bedrock_character_slots.viafabricplus.eyebrow_color";
            case SCLERA -> "bedrock_character_slots.viafabricplus.sclera_color";
            case MOUTH -> "bedrock_character_slots.viafabricplus.mouth_color";
        };
    }

    private void nextColorChannel() {
        final List<ColorTarget> targets = this.availableColors;
        if (targets.size() < 2) {
            return;
        }
        this.colorTarget = targets.get((targets.indexOf(this.colorTarget) + 1) % targets.size());
        this.selectedColor = this.colorTarget.paletteIndex(this.currentColor());
        this.editFailed = false;
        this.acquisitionFailed = false;
        this.updateControls();
    }

    private boolean isEquipped(final WardrobeItem item, final Slot slot) {
        return slot.pieceIds().stream().anyMatch(item::matches);
    }

    private boolean isSaved(final WardrobeItem item) {
        return this.wardrobe.slots().stream().anyMatch(slot -> this.isEquipped(item, slot))
            || BedrockCharacterProfiles.hasPresetPiece(item) || this.category == Category.CAPES;
    }

    private boolean isEquippedHere(final WardrobeItem item, final Slot slot) {
        return this.category == Category.EMOTES
            ? item.matches(BedrockCharacterProfiles.emoteIds(slot, this.items).get(this.selectedEmoteSlot))
            : this.isLimbCategory() ? BedrockCharacterProfiles.limbEquipped(slot, item, this.limbSide)
            : this.isEquipped(item, slot);
    }

    private boolean isLimbCategory() {
        return this.category == Category.ARMS || this.category == Category.LEGS;
    }

    private void changeView(final View next) {
        this.view = next;
        this.confirmDelete = false;
        this.updateControls();
        if (next == View.WARDROBE) {
            this.loadCategory();
        }
    }

    private void toggleColors() {
        if (this.view == View.COLORS) {
            this.view = this.colorOrigin;
        } else {
            if (this.availableColors.isEmpty()) return;
            this.colorOrigin = this.view;
            this.colorTarget = this.availableColors.getFirst();
            this.selectedColor = this.colorTarget.paletteIndex(this.currentColor());
            this.editFailed = false;
            this.acquisitionFailed = false;
            this.view = View.COLORS;
        }
        this.updateControls();
    }

    private String currentColor() {
        return this.currentColor(this.colorTarget);
    }

    private String currentColor(final ColorTarget target) {
        if (this.wardrobe == null) {
            return "";
        }
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        if (target == ColorTarget.SKIN) {
            return slot.skinColor();
        }
        if (this.items == null || this.items.isEmpty()) {
            return "";
        }
        final WardrobeItem item = this.items.get(this.selectedItem);
        final JsonObject collection = slot.profile().getAsJsonObject("personaCollection");
        if (collection == null || !collection.has("universalApp")) {
            return "";
        }
        for (final JsonElement entry : collection.getAsJsonArray("universalApp")) {
            if (!entry.isJsonObject()) {
                continue;
            }
            final JsonObject piece = entry.getAsJsonObject();
            if (piece.has("id") && item.matches(piece.get("id").getAsString())
                && piece.has("col") && piece.getAsJsonArray("col").size() > target.channel()) {
                return piece.getAsJsonArray("col").get(target.channel()).getAsString();
            }
        }
        return "";
    }

    private void selectCategory(final Category category) {
        if (this.category == category) {
            return;
        }
        this.category = category;
        this.limbSide = BedrockLimbSide.BOTH;
        this.selectedItem = 0;
        this.itemPage = 0;
        this.items = null;
        this.itemsFailed = false;
        this.editFailed = false;
        this.acquisitionFailed = false;
        this.updateControls();
        this.loadCategory();
    }

    private void loadCategory() {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.wardrobe == null || this.itemsLoading
            || this.loadedCategory == this.category && this.items != null) {
            return;
        }
        final Category requested = this.category;
        this.itemsLoading = true;
        this.itemsFailed = false;
        BedrockCharacterProfiles.loadItems(account, requested).whenComplete((loaded, error) -> this.minecraft.execute(() -> {
            this.itemsLoading = false;
            if (this.minecraft.gui.screen() != this) {
                return;
            }
            if (this.category != requested) {
                this.loadCategory();
                return;
            }
            if (error != null) {
                this.itemsFailed = true;
                ViaFabricPlusBedrock.impl().logger().warn("Could not load Bedrock wardrobe items", error);
            } else {
                this.items = loaded;
                this.loadedCategory = requested;
                this.selectedItem = Math.min(this.selectedItem, Math.max(0, loaded.size() - 1));
            }
            this.updateControls();
        }));
    }

    private void loadAvatar(final BedrockAuthManager account) {
        this.activeAvatar = null;
        final long request = ++this.avatarRequest;
        BedrockCharacterProfiles.loadActiveAvatar(account).whenComplete((encoded, error) -> this.minecraft.execute(() -> {
            if (this.minecraft.gui.screen() != this || this.avatarRequest != request) {
                return;
            }
            if (error != null) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not load Bedrock character preview", error);
            } else {
                this.activeAvatar = encoded;
            }
        }));
    }

    private record ColorContext(BedrockAuthManager account, String profileHash, String pieceId, List<ColorTarget> targets) {}

    private void loadColors() {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        final View origin = this.view == View.COLORS ? this.colorOrigin : this.view;
        final Slot slot = this.wardrobe == null ? null : this.wardrobe.slots().get(this.selectedSlot);
        final WardrobeItem item = this.items == null || this.items.isEmpty() ? null : this.items.get(this.selectedItem);
        final List<ColorTarget> targets = origin == View.SLOTS ? List.of(ColorTarget.SKIN)
            : origin == View.WARDROBE && item != null && slot != null && this.isEquipped(item, slot)
                ? this.category.colorTargets() : List.of();
        if (account == null || this.loading || slot == null || !slot.occupied() || targets.isEmpty()) {
            this.colorContext = null;
            this.availableColors = List.of();
            this.colorsLoading = false;
            this.colorRequest++;
            return;
        }
        final ColorContext context = new ColorContext(account, slot.profileHash(), origin == View.SLOTS ? "" : item.packId(), targets);
        if (context.equals(this.colorContext)) return;
        this.colorContext = context;
        this.availableColors = List.of();
        this.colorsLoading = true;
        final long request = ++this.colorRequest;
        BedrockCharacterProfiles.loadColorTargets(account, slot, targets,
            origin == View.SLOTS ? List.of() : this.items).whenComplete((loaded, error) -> this.minecraft.execute(() -> {
                if (request != this.colorRequest) return;
                this.colorsLoading = false;
                if (this.minecraft.gui.screen() != this
                    || ViaFabricPlusBedrock.impl().account().get() != account) {
                    this.colorContext = null;
                    return;
                }
                if (error != null) {
                    ViaFabricPlusBedrock.impl().logger().warn("Could not load Bedrock character colors", error);
                } else {
                    this.availableColors = loaded;
                }
                this.updateControls();
            }));
    }

    private void changePage(final int offset) {
        if (this.items == null || this.items.isEmpty()) {
            return;
        }
        final int pages = (this.items.size() + this.pageSize() - 1) / this.pageSize();
        this.itemPage = Math.floorMod(this.itemPage + offset, pages);
        this.selectedItem = Math.min(this.itemPage * this.pageSize(), this.items.size() - 1);
        this.updateControls();
    }

    private void updateControls() {
        this.loadColors();
        this.updateColorSwatches();
        this.refreshButton.active = !this.loading && !this.saving && ViaFabricPlusBedrock.impl().account().get() != null;
        final boolean canEditSides = this.isLimbCategory() && this.wardrobe != null
            && this.items != null && !this.items.isEmpty()
            && (BedrockCharacterProfiles.canEditLimbSides(this.wardrobe, this.wardrobe.slots().get(this.selectedSlot),
                this.items, this.items.get(this.selectedItem))
                || BedrockCharacterProfiles.canResetLimb(this.wardrobe.slots().get(this.selectedSlot),
                    this.category, this.items, BedrockLimbSide.BOTH));
        if (this.isLimbCategory() && !canEditSides) {
            this.limbSide = BedrockLimbSide.BOTH;
        }

        this.slotsTab.visible = this.view != View.COLORS && this.view != View.PRESETS;
        this.wardrobeTab.visible = this.view != View.COLORS && this.view != View.PRESETS;
        this.sizeTab.visible = this.view != View.COLORS && this.view != View.PRESETS;
        this.slotsTab.active = this.view != View.SLOTS;
        this.wardrobeTab.active = this.view != View.WARDROBE;
        this.sizeTab.active = this.view != View.SIZE;
        for (final Button button : this.slotButtons) {
            button.visible = this.view != View.COLORS && this.view != View.PRESETS;
        }
        for (final Button button : this.presetButtons) {
            button.visible = this.view == View.PRESETS;
            button.active = !this.saving;
        }
        for (int index = 0; index < this.categoryButtons.length; index++) {
            this.categoryButtons[index].visible = this.view == View.WARDROBE && !this.compactCategories();
            this.categoryButtons[index].active = this.category != Category.values()[index];
        }
        this.compactCategory.visible = this.view == View.WARDROBE && this.compactCategories();
        this.compactCategory.active = !this.saving;
        this.compactCategory.setValue(this.category);
        for (int index = 0; index < this.emoteSlotButtons.length; index++) {
            this.emoteSlotButtons[index].visible = this.view == View.WARDROBE && this.category == Category.EMOTES;
            this.emoteSlotButtons[index].active = !this.saving && index != this.selectedEmoteSlot;
        }
        for (final BedrockLimbSide side : BedrockLimbSide.values()) {
            final Button button = this.limbSideButtons[side.ordinal()];
            button.visible = this.view == View.WARDROBE && this.isLimbCategory();
            button.active = !this.saving && side != this.limbSide && (side == BedrockLimbSide.BOTH
                || canEditSides);
        }
        final Slot sizeSlot = this.wardrobe == null ? null : this.wardrobe.slots().get(this.selectedSlot);
        final Height currentHeight = sizeSlot == null ? null : BedrockCharacterProfiles.height(sizeSlot).orElse(null);
        for (int index = 0; index < this.heightButtons.length; index++) {
            this.heightButtons[index].visible = this.view == View.SIZE;
            this.heightButtons[index].active = !this.saving && !this.loading && sizeSlot != null && sizeSlot.occupied()
                && currentHeight != null && currentHeight != Height.values()[index];
        }
        for (int index = 0; index < this.armSizeButtons.length; index++) {
            this.armSizeButtons[index].visible = this.view == View.SIZE;
            this.armSizeButtons[index].active = !this.saving && !this.loading && sizeSlot != null && sizeSlot.occupied()
                && ("wide".equals(sizeSlot.arm()) || "slim".equals(sizeSlot.arm()))
                && !sizeSlot.arm().equals(index == 0 ? "slim" : "wide");
        }
        this.previewEmote.visible = this.view == View.WARDROBE && this.category == Category.EMOTES;
        this.previewEmote.active = this.items != null && !this.items.isEmpty()
            && "persona_emote".equals(this.items.get(this.selectedItem).type());
        this.previousItem.visible = this.view == View.WARDROBE;
        this.nextItem.visible = this.view == View.WARDROBE;
        this.useSlot.visible = this.view == View.SLOTS;
        this.deleteSlot.visible = this.view == View.SLOTS;
        this.editPiece.visible = this.view == View.WARDROBE || this.view == View.COLORS;
        this.resetLimb.visible = this.view == View.WARDROBE && this.isLimbCategory();
        this.resetLimb.active = !this.saving && !this.loading && !this.itemsLoading && this.wardrobe != null
            && this.items != null && this.loadedCategory == this.category
            && BedrockCharacterProfiles.canResetLimb(this.wardrobe.slots().get(this.selectedSlot),
                this.category, this.items, this.limbSide);
        this.colorButton.visible = this.view == View.COLORS || (this.colorsLoading || !this.availableColors.isEmpty())
            && (this.view == View.SLOTS || this.view == View.WARDROBE);
        this.colorChannelButton.visible = this.view == View.COLORS && this.colorOrigin == View.WARDROBE
            && this.availableColors.size() > 1;
        this.colorChannelButton.setMessage(Component.translatable(this.colorLabel()));
        this.refreshButton.visible = this.view != View.COLORS && this.view != View.PRESETS;
        this.presetBackButton.visible = this.view == View.PRESETS;
        this.presetBackButton.active = !this.saving;
        this.colorButton.setMessage(Component.translatable(this.view == View.COLORS
            ? "bedrock_character_slots.viafabricplus.back"
            : this.view == View.SLOTS ? "bedrock_character_slots.viafabricplus.skin_tone"
            : this.category.colorTargets().isEmpty() ? "bedrock_character_slots.viafabricplus.choose_color"
            : colorLabel(this.category.colorTargets().getFirst())));
        this.colorButton.active = !this.saving && !this.loading && (this.view == View.COLORS || !this.availableColors.isEmpty() && this.wardrobe != null
            && this.wardrobe.slots().get(this.selectedSlot).occupied()
            && (this.view == View.SLOTS || this.view == View.WARDROBE
                && !this.category.colorTargets().isEmpty()
                && this.items != null
                && !this.items.isEmpty() && this.isEquipped(this.items.get(this.selectedItem),
                    this.wardrobe.slots().get(this.selectedSlot))));
        final boolean activeSlot = this.wardrobe != null && this.wardrobe.activeSlot() == this.selectedSlot + 1;
        final boolean occupied = this.wardrobe != null && this.wardrobe.slots().get(this.selectedSlot).occupied();
        this.useSlot.setMessage(Component.translatable(!occupied
            ? "bedrock_character_slots.viafabricplus.create"
            : activeSlot
            ? this.characterSelected ? "bedrock_character_slots.viafabricplus.world_active"
                : "bedrock_character_slots.viafabricplus.use_in_worlds"
            : "bedrock_character_slots.viafabricplus.use_slot"));
        this.useSlot.active = this.wardrobe != null && !this.saving && !this.loading
            && (!occupied || !activeSlot || !this.characterSelected);
        this.deleteSlot.setMessage(Component.translatable(!occupied
            ? "bedrock_character_slots.viafabricplus.copy_active"
            : this.confirmDelete ? "bedrock_character_slots.viafabricplus.confirm_delete"
                : "bedrock_character_slots.viafabricplus.delete"));
        this.deleteSlot.active = this.wardrobe != null && !this.saving && !this.loading && (occupied
            ? this.wardrobe.slots().stream().filter(Slot::occupied).count() > 1
            : this.wardrobe.activeSlot() > 0
                && this.wardrobe.slots().get(this.wardrobe.activeSlot() - 1).occupied());
        final boolean hasPages = this.items != null && this.items.size() > this.pageSize();
        this.previousItem.active = hasPages;
        this.nextItem.active = hasPages;
        if (this.view == View.COLORS) {
            this.editPiece.setMessage(Component.translatable("bedrock_character_slots.viafabricplus.apply_color"));
            this.editPiece.active = !this.saving && !this.loading && this.selectedColor >= 0
                && this.availableColors.contains(this.colorTarget)
                && (this.colorTarget == ColorTarget.SKIN || this.items != null)
                && this.selectedColor != this.colorTarget.paletteIndex(this.currentColor());
        } else if (this.view == View.WARDROBE && this.wardrobe != null && this.items != null && !this.items.isEmpty()) {
            final WardrobeItem item = this.items.get(this.selectedItem);
            final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
            final boolean equipped = this.isEquippedHere(item, slot);
            this.editPiece.setMessage(!equipped && !item.canEquip()
                ? Component.translatable(item.price() == 0 ? "bedrock_character_slots.viafabricplus.get"
                    : "bedrock_character_slots.viafabricplus.buy", item.price())
                : Component.translatable(this.pieceActionLabel(equipped)));
            this.editPiece.active = !this.saving && !this.loading && slot.occupied()
                && (equipped || item.canEquip() || item.price() >= 0);
        } else {
            this.editPiece.active = false;
        }
        final List<Button> footer = List.of(this.previousItem, this.nextItem, this.useSlot, this.deleteSlot,
                this.editPiece, this.resetLimb, this.colorButton, this.refreshButton, this.presetBackButton, this.previewEmote)
            .stream().filter(button -> button.visible).toList();
        final int buttonWidth = Math.min(120, (this.width - 24 - (footer.size() - 1) * 4) / footer.size());
        int x = (this.width - footer.size() * buttonWidth - (footer.size() - 1) * 4) / 2;
        for (final Button button : footer) {
            button.setWidth(buttonWidth);
            button.setX(x);
            x += buttonWidth + 4;
        }
    }

    private String pieceActionLabel(final boolean equipped) {
        return switch (this.category) {
            case EMOTES -> equipped ? "bedrock_character_slots.viafabricplus.remove_emote"
                : "bedrock_character_slots.viafabricplus.use_emote";
            case CAPES -> equipped ? "bedrock_character_slots.viafabricplus.remove_cape"
                : "bedrock_character_slots.viafabricplus.use_cape";
            default -> equipped ? "bedrock_character_slots.viafabricplus.remove_piece"
                : "bedrock_character_slots.viafabricplus.use_piece";
        };
    }

    private void changeArmSize(final String armSize) {
        if (this.wardrobe == null || this.saving) {
            return;
        }
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null) {
            return;
        }
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        this.saveCharacterEdit(account, slot, BedrockCharacterProfiles.changeArmSize(
            account, slot.number(), slot.profileHash(), armSize));
    }

    private void changeHeight(final Height height) {
        if (this.wardrobe == null || this.saving) {
            return;
        }
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null) {
            return;
        }
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        this.saveCharacterEdit(account, slot, BedrockCharacterProfiles.changeHeight(
            account, slot.number(), slot.profileHash(), height));
    }

    private void changePiece() {
        if (this.view == View.COLORS) {
            this.applyColor();
            return;
        }
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.wardrobe == null || this.items == null || this.items.isEmpty() || this.saving) {
            return;
        }
        final WardrobeItem item = this.items.get(this.selectedItem);
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        final boolean remove = this.isEquippedHere(item, slot);
        if (!remove && !item.canEquip()) {
            if (item.price() > 0) {
                VFPScreen.setScreen(new ConfirmScreen(confirmed -> {
                    VFPScreen.setScreen(this);
                    if (confirmed) this.acquireItem(account, this.category, item);
                }, Component.translatable("bedrock_character_slots.viafabricplus.buy_confirm", item.name()),
                    Component.translatable("bedrock_character_slots.viafabricplus.buy_explanation", item.price())));
            } else if (item.price() == 0) {
                this.acquireItem(account, this.category, item);
            }
            return;
        }
        final var operation = this.category == Category.EMOTES
            ? BedrockCharacterProfiles.changeEmote(account, slot.number(), slot.profileHash(),
                this.items, item, this.selectedEmoteSlot, remove)
            : this.category == Category.CAPES
                ? BedrockCharacterProfiles.changeCape(account, slot.number(), slot.profileHash(), this.items, item, remove)
            : this.isLimbCategory()
                ? BedrockCharacterProfiles.changeLimb(account, slot.number(), slot.profileHash(), this.items, item, this.limbSide, remove)
                : BedrockCharacterProfiles.changePiece(account, slot.number(), slot.profileHash(), this.items, item, remove);
        this.saveCharacterEdit(account, slot, operation);
    }

    private void resetLimb() {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.wardrobe == null || this.items == null || this.saving
            || this.loading || this.itemsLoading || this.loadedCategory != this.category) return;
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        if (!BedrockCharacterProfiles.canResetLimb(slot, this.category, this.items, this.limbSide)) return;
        this.saveCharacterEdit(account, slot, BedrockCharacterProfiles.resetLimb(account, slot.number(),
            slot.profileHash(), this.category, this.items, this.limbSide));
    }

    private void saveCharacterEdit(final BedrockAuthManager account, final Slot slot,
                                 final CompletableFuture<AccountWardrobe> operation) {
        this.saving = true;
        this.editFailed = false;
        this.acquisitionFailed = false;
        this.updateControls();
        operation
            .whenComplete((loaded, error) -> this.minecraft.execute(() -> {
                if (this.minecraft.gui.screen() != this) {
                    return;
                }
                this.saving = false;
                if (error != null) {
                    this.editFailed = true;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not edit Bedrock character piece", error);
                } else {
                    this.wardrobe = loaded;
                    if (loaded.activeSlot() == slot.number()) {
                        this.loadAvatar(account);
                        if (this.characterSelected) {
                            this.refreshCharacter(account);
                            return;
                        }
                    }
                }
                this.updateControls();
            }));
    }

    private void acquireItem(final BedrockAuthManager account, final Category category, final WardrobeItem item) {
        if (this.saving || this.loading || ViaFabricPlusBedrock.impl().account().get() != account) return;
        this.saving = true;
        this.acquiring = true;
        this.acquisitionFailed = false;
        this.editFailed = false;
        this.updateControls();
        BedrockMarketplaceTransactions.acquire(account, category, item).whenComplete((loaded, error) ->
            this.minecraft.execute(() -> {
                this.saving = false;
                this.acquiring = false;
                this.wallet.refresh();
                if (ViaFabricPlusBedrock.impl().account().get() != account) return;
                if (error != null) {
                    this.acquisitionFailed = true;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not acquire Bedrock wardrobe item", error);
                } else if (this.category == category) {
                    this.items = loaded;
                    this.loadedCategory = category;
                    for (int index = 0; index < loaded.size(); index++) {
                        if (loaded.get(index).id().equals(item.id())) {
                            this.selectedItem = index;
                            this.itemPage = index / this.pageSize();
                            break;
                        }
                    }
                }
                if (this.minecraft.gui.screen() == this) this.updateControls();
            }));
    }

    private void applyColor() {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.wardrobe == null || this.saving || this.selectedColor < 0
            || !this.availableColors.contains(this.colorTarget)) {
            return;
        }
        final Slot slot = this.wardrobe.slots().get(this.selectedSlot);
        this.saving = true;
        this.editFailed = false;
        this.acquisitionFailed = false;
        this.updateControls();
        BedrockCharacterProfiles.changeColor(account, slot.number(), slot.profileHash(), this.colorTarget,
            this.palette().get(this.selectedColor), this.colorTarget == ColorTarget.SKIN ? List.of() : this.items)
            .whenComplete((loaded, error) -> this.minecraft.execute(() -> {
                if (this.minecraft.gui.screen() != this) {
                    return;
                }
                this.saving = false;
                if (error != null) {
                    this.editFailed = true;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not change Bedrock character color", error);
                } else {
                    this.wardrobe = loaded;
                    if (loaded.activeSlot() == slot.number()) {
                        this.loadAvatar(account);
                        if (this.characterSelected) {
                            this.refreshCharacter(account);
                            return;
                        }
                    }
                }
                this.updateControls();
            }));
    }

    private void selectSlot() {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.wardrobe == null || this.saving) {
            return;
        }
        final int slotNumber = this.selectedSlot + 1;
        this.saving = true;
        this.selectionFailed = false;
        this.updateControls();
        BedrockCharacterProfiles.selectSlot(account, slotNumber).whenComplete((loaded, error) -> this.minecraft.execute(() -> {
            if (this.minecraft.gui.screen() != this) {
                return;
            }
            if (error != null) {
                this.saving = false;
                this.selectionFailed = true;
                ViaFabricPlusBedrock.impl().logger().warn("Could not select Bedrock character slot", error);
            } else {
                this.wardrobe = loaded;
                this.loadAvatar(account);
                if (this.characterSelected) {
                    this.refreshCharacter(account);
                    return;
                }
                this.saving = false;
            }
            this.updateControls();
        }));
    }

    private void useSelectedSlot() {
        if (this.wardrobe != null && !this.wardrobe.slots().get(this.selectedSlot).occupied()) {
            this.changeView(View.PRESETS);
            return;
        }
        if (this.wardrobe != null && this.wardrobe.activeSlot() == this.selectedSlot + 1) {
            final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
            if (account != null) {
                this.prepareCharacter(account);
            }
        } else {
            this.selectSlot();
        }
    }

    private void createCharacter(final boolean copyActive, final Starter starter) {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.wardrobe == null || this.saving) {
            return;
        }
        final Slot target = this.wardrobe.slots().get(this.selectedSlot);
        this.saving = true;
        this.selectionFailed = false;
        this.updateControls();
        final var operation = copyActive
            ? BedrockCharacterProfiles.copyActiveToSlot(account, target.number(), target.profileHash())
            : BedrockCharacterProfiles.createStarterCharacter(account, target.number(), target.profileHash(), starter);
        operation
            .whenComplete((loaded, error) -> this.minecraft.execute(() -> {
                if (this.minecraft.gui.screen() != this) {
                    return;
                }
                if (error != null) {
                    this.saving = false;
                    this.selectionFailed = true;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not create Bedrock character", error);
                } else {
                    this.wardrobe = loaded;
                    this.view = View.SLOTS;
                    this.loadAvatar(account);
                    if (this.characterSelected) {
                        this.refreshCharacter(account);
                        return;
                    }
                    this.saving = false;
                }
                this.updateControls();
            }));
    }

    private void deleteSelectedSlot() {
        if (this.wardrobe != null && !this.wardrobe.slots().get(this.selectedSlot).occupied()) {
            this.createCharacter(true, null);
            return;
        }
        if (!this.confirmDelete) {
            this.confirmDelete = true;
            this.updateControls();
            return;
        }
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.wardrobe == null || this.saving) {
            return;
        }
        final Slot target = this.wardrobe.slots().get(this.selectedSlot);
        final boolean deletingActive = this.wardrobe.activeSlot() == target.number();
        this.confirmDelete = false;
        this.saving = true;
        this.selectionFailed = false;
        this.updateControls();
        BedrockCharacterProfiles.deleteSlot(account, target.number(), target.profileHash())
            .whenComplete((loaded, error) -> this.minecraft.execute(() -> {
                if (this.minecraft.gui.screen() != this) {
                    return;
                }
                if (error != null) {
                    this.saving = false;
                    this.selectionFailed = true;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not delete Bedrock character", error);
                } else {
                    this.wardrobe = loaded;
                    if (deletingActive) {
                        this.loadAvatar(account);
                        if (this.characterSelected) {
                            this.refreshCharacter(account);
                            return;
                        }
                    }
                    this.saving = false;
                }
                this.updateControls();
            }));
    }

    private void refreshCharacter(final BedrockAuthManager account) {
        try {
            ViaFabricPlusBedrock.impl().appearances()
                .select(BedrockAppearanceStore.accountId(account), Selection.STEVE);
            this.characterSelected = false;
            this.prepareCharacter(account);
        } catch (java.io.IOException e) {
            this.saving = false;
            this.modelFailed = true;
            ViaFabricPlusBedrock.impl().logger().warn("Could not retire the previous account character", e);
            this.updateControls();
        }
    }

    private void prepareCharacter(final BedrockAuthManager account) {
        this.saving = true;
        this.modelFailed = false;
        this.liveFailed = false;
        this.liveRequestGeneration++;
        this.updateControls();
        final BedrockAppearanceStore store = ViaFabricPlusBedrock.impl().appearances();
        final String accountId = BedrockAppearanceStore.accountId(account);
        BedrockCharacterProfiles.loadActiveModel(account).whenComplete((prepared, error) -> this.minecraft.execute(() -> {
            if (this.minecraft.gui.screen() != this || !accountId.equals(BedrockAppearanceStore.accountId(
                    ViaFabricPlusBedrock.impl().account().get()))) {
                return;
            }
            this.saving = false;
            if (error != null) {
                this.modelFailed = true;
                ViaFabricPlusBedrock.impl().logger().warn("Could not use Bedrock account character in worlds", error);
            } else {
                try {
                    final var appearance = prepared.importInto(store, accountId);
                    this.characterSelected = true;
                    final int liveGeneration = this.liveRequestGeneration;
                    final var confirmation = BedrockSkinChange.request(appearance);
                    if (confirmation != null) {
                        confirmation.whenComplete((confirmed, liveError) -> this.minecraft.execute(() -> {
                            if (this.minecraft.gui.screen() == this && this.liveRequestGeneration == liveGeneration
                                    && (liveError != null || !Boolean.TRUE.equals(confirmed))) {
                                this.liveFailed = true;
                            }
                        }));
                    }
                } catch (java.io.IOException e) {
                    this.modelFailed = true;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not save the account character", e);
                } catch (RuntimeException e) {
                    this.liveFailed = true;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not request live Bedrock character skin", e);
                }
            }
            this.updateControls();
        }));
    }

    private void refresh() {
        final BedrockAuthManager account = ViaFabricPlusBedrock.impl().account().get();
        if (account == null || this.loading || this.saving) {
            return;
        }
        this.loading = true;
        this.purchaseStatus = Component.translatable("bedrock_marketplace.viafabricplus.synchronizing");
        this.colorContext = null;
        this.availableColors = List.of();
        this.colorsLoading = false;
        this.colorRequest++;
        this.updateControls();
        this.failed = false;
        this.selectionFailed = false;
        this.modelFailed = false;
        this.confirmDelete = false;
        this.liveFailed = false;
        this.liveRequestGeneration++;
        BedrockMarketplaceTransactions.redeemXbox(account).whenComplete((result, error) -> this.minecraft.execute(() -> {
            if (ViaFabricPlusBedrock.impl().account().get() != account || this.minecraft.gui.screen() != this) {
                this.loading = false;
                this.purchaseStatus = null;
                return;
            }
            if (error != null) {
                this.purchaseStatus = Component.translatable("bedrock_marketplace.viafabricplus.sync_failed");
                ViaFabricPlusBedrock.impl().logger().warn("Could not synchronize Microsoft Store purchases", error);
            } else {
                this.purchaseStatus = result.failed() == 0 ? null
                    : Component.translatable("bedrock_marketplace.viafabricplus.sync_partial", result.failed());
            }
            this.wallet.refresh();
            this.loadWardrobe(account);
        }));
    }

    private void loadWardrobe(final BedrockAuthManager account) {
        BedrockCharacterProfiles.load(account).whenComplete((loaded, error) -> this.minecraft.execute(() -> {
            this.loading = false;
            if (this.minecraft.gui.screen() != this || ViaFabricPlusBedrock.impl().account().get() != account) {
                return;
            }
            if (error != null) {
                this.failed = true;
                ViaFabricPlusBedrock.impl().logger().warn("Could not load Bedrock character slots", error);
            } else {
                if (this.wardrobe == null && loaded.activeSlot() > 0
                    && loaded.activeSlot() <= loaded.slots().size()) {
                    this.selectedSlot = loaded.activeSlot() - 1;
                }
                this.wardrobe = loaded;
                try {
                    final var appearance = ViaFabricPlusBedrock.impl().appearances()
                        .load(BedrockAppearanceStore.accountId(account));
                    this.characterSelected = loaded.activeSlot() > 0
                        && ViaFabricPlusBedrock.impl().appearances().usesAccountCharacter(
                            BedrockAppearanceStore.accountId(account), loaded.slots().get(loaded.activeSlot() - 1));
                    if (appearance.selection() == Selection.PERSONA && !this.characterSelected) {
                        ViaFabricPlusBedrock.impl().appearances()
                            .select(BedrockAppearanceStore.accountId(account), Selection.STEVE);
                        this.modelFailed = true;
                    }
                } catch (java.io.IOException e) {
                    this.characterSelected = false;
                    ViaFabricPlusBedrock.impl().logger().warn("Could not load selected Bedrock character model", e);
                }
                this.items = null;
                this.loadedCategory = null;
                this.itemsFailed = false;
                this.updateControls();
                this.loadAvatar(account);
                if (this.view == View.WARDROBE) {
                    this.loadCategory();
                }
            }
        }));
    }

}
