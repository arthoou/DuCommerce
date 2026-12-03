package com.arthou.ducommerce.client.screen;

import com.arthou.ducommerce.block.CashRegisterBlockEntity;
import com.arthou.ducommerce.network.CommerceNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class CashRegisterScreen extends Screen {
    private static final int PANEL_COLOR = 0xD81B2028;
    private static final int SLOT_COLOR = 0xAA2E3644;
    private static final int SLOT_HOVER = 0xCC43536A;
    private static final int ACCENT = 0xFFFFCC32;
    private static final int SLOT = 24;
    private static final int GAP = 5;
    private static final int MIN_COLUMNS = 7;

    private final BlockPos pos;
    private final boolean configure;
    private final List<ItemStack> offers;
    private final int[] selected;
    private ItemStack currency;
    private ItemStack copiedStack = ItemStack.EMPTY;
    private Button buyButton;
    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int columns;
    private int offerRows;

    public CashRegisterScreen(BlockPos pos, ItemStack currency, List<ItemStack> offers, boolean configure) {
        super(Component.translatable(configure ? "screen.ducommerce.cash_register.configure_title" : "screen.ducommerce.cash_register.title"));
        this.pos = pos;
        this.configure = configure;
        this.currency = currency.isEmpty() ? new ItemStack(Items.DIAMOND, CashRegisterBlockEntity.DEFAULT_PRICE) : currency.copy();
        this.offers = new ArrayList<>(offers.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList());
        if (configure) {
            while (this.offers.size() < MIN_COLUMNS) {
                this.offers.add(ItemStack.EMPTY);
            }
        }
        this.selected = new int[this.offers.size()];
    }

    @Override
    protected void init() {
        columns = Math.max(MIN_COLUMNS, Math.min(9, Math.max(1, offers.size())));
        offerRows = Math.max(1, (int) Math.ceil(offers.size() / (double) columns));
        int gridWidth = columns * SLOT + (columns - 1) * GAP;
        panelWidth = Math.max(gridWidth + 34, configure ? 9 * SLOT + 8 * GAP + 34 : gridWidth + 34);
        panelHeight = configure ? 98 + offerRows * (SLOT + GAP) + 3 * (SLOT + GAP) + 36 : 64 + offerRows * SLOT + (offerRows - 1) * GAP + 44;
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;

        if (!configure) {
            buyButton = addRenderableWidget(Button.builder(Component.translatable("screen.ducommerce.cash_register.buy"), button -> buySelected())
                    .bounds(panelLeft + panelWidth / 2 - 58, panelTop + panelHeight - 31, 116, 20)
                    .build());
            buyButton.active = !offers.isEmpty();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, width, height, 0x66000000);
        guiGraphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, PANEL_COLOR);
        guiGraphics.drawCenteredString(font, title, width / 2, panelTop + 12, 0xFFFFFFFF);
        guiGraphics.drawCenteredString(font, Component.translatable("screen.ducommerce.cash_register.price", currency.getCount(), currency.getHoverName()), width / 2, panelTop + 28, 0xFFE9ECF2);

        if (configure) {
            renderConfigure(guiGraphics, mouseX, mouseY);
        } else {
            renderShop(guiGraphics, mouseX, mouseY);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if (configure && !copiedStack.isEmpty()) {
            guiGraphics.renderItem(copiedStack, mouseX + 8, mouseY + 8);
            guiGraphics.renderItemDecorations(font, copiedStack, mouseX + 8, mouseY + 8);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (configure) {
            return clickConfigure((int) mouseX, (int) mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
        }

        int index = hoveredOfferIndex((int) mouseX, (int) mouseY);
        if (index >= 0) {
            if (button == 0) {
                selected[index] = Math.min(64, selected[index] + 1);
                return true;
            }
            if (button == 1) {
                selected[index] = Math.max(0, selected[index] - 1);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (configure) {
            saveConfiguration();
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void renderShop(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (offers.isEmpty()) {
            guiGraphics.drawCenteredString(font, Component.translatable("screen.ducommerce.cash_register.empty"), width / 2, panelTop + 58, 0xFFE9ECF2);
            return;
        }

        for (int index = 0; index < offers.size(); index++) {
            SlotRect rect = offerSlotRect(index);
            renderSlot(guiGraphics, rect, offers.get(index), mouseX, mouseY, selected[index]);
        }
    }

    private void renderConfigure(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        SlotRect currencyRect = currencySlotRect();
        guiGraphics.drawString(font, Component.translatable("screen.ducommerce.cash_register.currency"), currencyRect.x, currencyRect.y - 11, 0xFFE9ECF2);
        renderSlot(guiGraphics, currencyRect, currency, mouseX, mouseY, 0);

        guiGraphics.drawString(font, Component.translatable("screen.ducommerce.cash_register.offers"), offerSlotRect(0).x, offerSlotRect(0).y - 11, 0xFFE9ECF2);
        for (int index = 0; index < offers.size(); index++) {
            renderSlot(guiGraphics, offerSlotRect(index), offers.get(index), mouseX, mouseY, 0);
        }

        guiGraphics.drawString(font, Component.translatable("screen.ducommerce.cash_register.inventory"), inventorySlotRect(0).x, inventorySlotRect(0).y - 11, 0xFFE9ECF2);
        Inventory inventory = minecraft.player.getInventory();
        for (int index = 0; index < 27; index++) {
            renderSlot(guiGraphics, inventorySlotRect(index), inventory.items.get(index + 9), mouseX, mouseY, 0);
        }
        for (int index = 0; index < 9; index++) {
            renderSlot(guiGraphics, hotbarSlotRect(index), inventory.items.get(index), mouseX, mouseY, 0);
        }
    }

    private void renderSlot(GuiGraphics guiGraphics, SlotRect rect, ItemStack stack, int mouseX, int mouseY, int selectedCount) {
        boolean hovered = mouseX >= rect.x && mouseX < rect.x + SLOT && mouseY >= rect.y && mouseY < rect.y + SLOT;
        guiGraphics.fill(rect.x, rect.y, rect.x + SLOT, rect.y + SLOT, hovered ? SLOT_HOVER : SLOT_COLOR);
        if (selectedCount > 0) {
            guiGraphics.fill(rect.x, rect.y + SLOT - 3, rect.x + SLOT, rect.y + SLOT, ACCENT);
        }
        if (!stack.isEmpty()) {
            guiGraphics.renderItem(stack, rect.x + 4, rect.y + 4);
            guiGraphics.renderItemDecorations(font, stack, rect.x + 4, rect.y + 4);
        }
        if (selectedCount > 0) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0F, 0.0F, 200.0F);
            guiGraphics.drawString(font, String.valueOf(selectedCount), rect.x + SLOT - 8, rect.y + SLOT - 10, 0xFFFFFFFF);
            guiGraphics.pose().popPose();
        }
        if (hovered && !stack.isEmpty()) {
            guiGraphics.renderTooltip(font, stack, mouseX, mouseY);
        }
    }

    private boolean clickConfigure(int mouseX, int mouseY, int button) {
        int inventoryIndex = hoveredInventoryIndex(mouseX, mouseY);
        if (inventoryIndex >= 0) {
            ItemStack stack = minecraft.player.getInventory().items.get(inventoryIndex);
            if (!stack.isEmpty()) {
                copiedStack = stack.copy();
            }
            return true;
        }

        if (isInside(currencySlotRect(), mouseX, mouseY)) {
            if (button == 1) {
                currency = new ItemStack(Items.DIAMOND, CashRegisterBlockEntity.DEFAULT_PRICE);
            } else if (!copiedStack.isEmpty()) {
                currency = copiedStack.copy();
            }
            return true;
        }

        int offerIndex = hoveredOfferIndex(mouseX, mouseY);
        if (offerIndex >= 0) {
            ensureOfferSlot(offerIndex);
            if (button == 1) {
                offers.set(offerIndex, ItemStack.EMPTY);
            } else if (!copiedStack.isEmpty()) {
                offers.set(offerIndex, copiedStack.copy());
                appendBlankOfferSlotIfNeeded();
            }
            return true;
        }
        return false;
    }

    private void appendBlankOfferSlotIfNeeded() {
        if (offers.stream().noneMatch(ItemStack::isEmpty)) {
            offers.add(ItemStack.EMPTY);
            rebuildWidgets();
        }
    }

    private void ensureOfferSlot(int index) {
        while (offers.size() <= index) {
            offers.add(ItemStack.EMPTY);
        }
    }

    private void saveConfiguration() {
        List<ItemStack> savedOffers = offers.stream()
                .filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
        CommerceNetwork.configureCashRegister(pos, currency, savedOffers);
    }

    private void buySelected() {
        for (int index = 0; index < selected.length; index++) {
            if (selected[index] > 0) {
                CommerceNetwork.buyCashRegisterFood(pos, index, selected[index]);
                selected[index] = 0;
            }
        }
    }

    private int hoveredOfferIndex(int mouseX, int mouseY) {
        for (int index = 0; index < offers.size(); index++) {
            if (isInside(offerSlotRect(index), mouseX, mouseY)) {
                return index;
            }
        }
        return -1;
    }

    private int hoveredInventoryIndex(int mouseX, int mouseY) {
        for (int index = 0; index < 27; index++) {
            if (isInside(inventorySlotRect(index), mouseX, mouseY)) {
                return index + 9;
            }
        }
        for (int index = 0; index < 9; index++) {
            if (isInside(hotbarSlotRect(index), mouseX, mouseY)) {
                return index;
            }
        }
        return -1;
    }

    private boolean isInside(SlotRect rect, int mouseX, int mouseY) {
        return mouseX >= rect.x && mouseX < rect.x + SLOT && mouseY >= rect.y && mouseY < rect.y + SLOT;
    }

    private SlotRect currencySlotRect() {
        return new SlotRect(panelLeft + 17, panelTop + 54);
    }

    private SlotRect offerSlotRect(int index) {
        int row = index / columns;
        int column = index % columns;
        int gridWidth = columns * SLOT + (columns - 1) * GAP;
        int x = panelLeft + (panelWidth - gridWidth) / 2 + column * (SLOT + GAP);
        int y = panelTop + (configure ? 90 : 52) + row * (SLOT + GAP);
        return new SlotRect(x, y);
    }

    private SlotRect inventorySlotRect(int index) {
        int row = index / 9;
        int column = index % 9;
        int gridWidth = 9 * SLOT + 8 * GAP;
        int x = panelLeft + (panelWidth - gridWidth) / 2 + column * (SLOT + GAP);
        int y = panelTop + 95 + offerRows * (SLOT + GAP) + row * (SLOT + GAP);
        return new SlotRect(x, y);
    }

    private SlotRect hotbarSlotRect(int index) {
        int gridWidth = 9 * SLOT + 8 * GAP;
        int x = panelLeft + (panelWidth - gridWidth) / 2 + index * (SLOT + GAP);
        int y = panelTop + 95 + offerRows * (SLOT + GAP) + 3 * (SLOT + GAP) + 8;
        return new SlotRect(x, y);
    }

    private record SlotRect(int x, int y) {
    }
}
