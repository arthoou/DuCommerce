package com.arthou.ducommerce.client.screen;

import com.arthou.ducurrency.client.ClientBalance;
import com.arthou.ducurrency.util.MoneyFormat;
import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import com.arthou.ducommerce.network.CommerceNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Fits 320x240. Stock is paged so all 54 slots and the inventory remain accessible. */
public final class VendingBoxScreen extends Screen {
    private static final int TEXT = 0xFF303030, MUTED = 0xFF555555, SLOT = 18, PAGE_SIZE = 27;
    private final BlockPos pos;
    private final boolean ownerMode;
    private String ownerName;
    private ItemStack saleItem;
    private long priceCents;
    private List<ItemStack> stock;
    private boolean setup, pendingBuy;
    private int stockPage, left, top, panelWidth, panelHeight, buyCount = 1;
    private Component feedback = Component.empty();
    private EditBox priceBox;
    private Button buyButton, minusButton, plusButton, saveButton;

    public VendingBoxScreen(BlockPos pos, String ownerName, ItemStack saleItem, long priceCents,
                            List<ItemStack> stock, boolean ownerMode) {
        super(tr(ownerMode ? "owner_title" : "shop_title"));
        this.pos = pos;
        this.ownerName = ownerName;
        this.saleItem = saleItem.copyWithCount(1);
        this.priceCents = priceCents;
        this.stock = normalizeStock(stock);
        this.ownerMode = ownerMode;
    }

    public boolean matches(BlockPos other) { return pos.equals(other); }

    public void applySnapshot(String ownerName, ItemStack saleItem, long priceCents, List<ItemStack> stock, Component feedback) {
        this.ownerName = ownerName;
        this.saleItem = saleItem.copyWithCount(1);
        this.priceCents = priceCents;
        this.stock = normalizeStock(stock);
        this.feedback = feedback;
        pendingBuy = false;
        if (priceBox != null && !priceBox.isFocused()) priceBox.setValue(Long.toString(priceCents / 100L));
        updateButtons();
    }

    @Override
    protected void init() {
        priceBox = null;
        saveButton = null;
        buyButton = minusButton = plusButton = null;
        panelWidth = ownerMode ? 300 : 280;
        panelHeight = ownerMode ? 230 : 200;
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        if (ownerMode) {
            addRenderableWidget(Button.builder(tr("tab_stock"), b -> setSetup(false))
                .bounds(left + 8, top + 22, 140, 20).build());
            addRenderableWidget(Button.builder(tr("tab_price"), b -> setSetup(true))
                .bounds(left + 152, top + 22, 140, 20).build());
            if (setup) {
                addRenderableWidget(Button.builder(tr("clear_item"), b -> CommerceNetwork.clearSaleItem(pos))
                    .bounds(left + 180, top + 57, 108, 20).build());
                priceBox = addRenderableWidget(new EditBox(font, left + 62, top + 88, 122, 18, tr("price")));
                priceBox.setFilter(value -> value.matches("\\d*"));
                priceBox.setMaxLength(17);
                priceBox.setValue(Long.toString(priceCents / 100L));
                saveButton = addRenderableWidget(Button.builder(tr("save_price"), b -> savePrice())
                    .bounds(left + 192, top + 87, 96, 20).build());
            } else {
                addRenderableWidget(Button.builder(Component.literal("<"), b -> stockPage = 0)
                    .bounds(left + 180, top + 82, 48, 20).build());
                addRenderableWidget(Button.builder(Component.literal(">"), b -> stockPage = 1)
                    .bounds(left + 240, top + 82, 48, 20).build());
            }
        } else {
            minusButton = addRenderableWidget(Button.builder(Component.literal("-"), b -> {
                buyCount--;
                updateButtons();
            }).bounds(left + 150, top + 111, 24, 20).build());
            plusButton = addRenderableWidget(Button.builder(Component.literal("+"), b -> {
                buyCount++;
                updateButtons();
            }).bounds(left + 240, top + 111, 24, 20).build());
            buyButton = addRenderableWidget(Button.builder(tr("buy"), b -> {
                pendingBuy = true;
                feedback = Component.empty();
                CommerceNetwork.buy(pos, buyCount, priceCents);
                updateButtons();
            }).bounds(left + 8, top + 163, 264, 20).build());
        }
        updateButtons();
    }

    @Override
    public void tick() {
        updateButtons();
        if (minecraft != null && minecraft.player != null && minecraft.player.distanceToSqr(pos.getCenter()) > 64.0D) onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFFC6C6C6);
        graphics.fill(left, top, left + panelWidth, top + 1, 0xFFFFFFFF);
        graphics.fill(left, top, left + 1, top + panelHeight, 0xFFFFFFFF);
        graphics.fill(left + panelWidth - 1, top, left + panelWidth, top + panelHeight, 0xFF555555);
        graphics.fill(left, top + panelHeight - 1, left + panelWidth, top + panelHeight, 0xFF555555);
        graphics.drawCenteredString(font, title, left + panelWidth / 2, top + 8, TEXT);
        if (ownerMode) renderOwner(graphics, mouseX, mouseY);
        else renderShop(graphics, mouseX, mouseY);
        // Screen.render also paints its background. Paint controls directly so the
        // blur is applied once, before the shop panel and its text.
        for (var renderable : renderables) renderable.render(graphics, mouseX, mouseY, partialTick);
        ItemStack hovered = hoveredItem(mouseX, mouseY);
        if (!hovered.isEmpty()) graphics.renderTooltip(font, hovered, mouseX, mouseY);
    }

    private void renderOwner(GuiGraphics graphics, int mouseX, int mouseY) {
        if (setup) {
            line(graphics, tr("item_for_sale"), 8, 47, 280, TEXT);
            renderSlot(graphics, saleSlot(), saleItem, mouseX, mouseY);
            line(graphics, itemName(), 32, 63, 138, TEXT);
            line(graphics, tr("price"), 8, 92, 50, TEXT);
            line(graphics, tr("pick_item_hint"), 8, 113, 280, MUTED);
        } else {
            line(graphics, tr("stock"), 8, 48, 162, TEXT);
            line(graphics, tr("stock_count", availableStock()), 180, 48, 108, TEXT);
            line(graphics, tr("stock_page", stockPage + 1), 180, 66, 108, MUTED);
            for (int index = 0; index < PAGE_SIZE; index++)
                renderSlot(graphics, stockSlot(index), stock.get(stockPage * PAGE_SIZE + index), mouseX, mouseY);
        }
        line(graphics, tr("inventory"), 8, 122, 162, TEXT);
        if (minecraft != null && minecraft.player != null) {
            for (int index = 0; index < 36; index++)
                renderSlot(graphics, inventorySlot(index), minecraft.player.getInventory().items.get(index), mouseX, mouseY);
        }
        wrapped(graphics, setup ? tr("setup_hint") : tr("stock_hint"), 180, setup ? 134 : 113, 108, MUTED, 178);
        wrapped(graphics, feedback, 180, 185, 108, TEXT, 224);
    }

    private void renderShop(GuiGraphics graphics, int mouseX, int mouseY) {
        line(graphics, tr("owner", ownerName), 8, 25, 264, MUTED);
        renderSlot(graphics, saleSlot(), saleItem, mouseX, mouseY);
        line(graphics, itemName(), 34, 45, 238, TEXT);
        line(graphics, tr("stock_count", availableStock()), 34, 60, 238, MUTED);
        line(graphics, tr("unit_price", MoneyFormat.currency(priceCents)), 8, 81, 264, TEXT);
        line(graphics, tr("balance", MoneyFormat.currency(ClientBalance.get())), 8, 96, 264, MUTED);
        line(graphics, tr("quantity"), 8, 117, 134, TEXT);
        graphics.drawCenteredString(font, Integer.toString(buyCount), left + 207, top + 117, TEXT);
        long total = total();
        line(graphics, tr("total", total < 0 ? "—" : MoneyFormat.currency(total)), 8, 142, 264, 0xFF24582A);
        Component status = feedback;
        if (status.getString().isBlank()) {
            if (pendingBuy) status = tr("buying");
            else if (availableStock() == 0) status = tr("sold_out");
            else if (total < 0) status = tr("invalid_total");
            else if (total > ClientBalance.get()) status = tr("low_balance");
        }
        line(graphics, status, 8, 187, 264, TEXT);
        if (mouseX >= left + 8 && mouseX < left + 272 && mouseY >= top + 185 && mouseY < top + 199
            && !status.getString().isBlank()) graphics.renderTooltip(font, status, mouseX, mouseY);
    }

    private void line(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        String value = text.getString();
        if (font.width(value) > maxWidth) value = font.plainSubstrByWidth(value, maxWidth - font.width("…")) + "…";
        graphics.drawString(font, value, left + x, top + y, color, false);
    }

    private void wrapped(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color, int bottom) {
        int offset = 0;
        for (var line : font.split(text, maxWidth)) {
            if (y + offset + font.lineHeight > bottom) break;
            graphics.drawString(font, line, left + x, top + y + offset, color, false);
            offset += font.lineHeight + 2;
        }
    }

    private void setSetup(boolean value) {
        setup = value;
        feedback = Component.empty();
        rebuildWidgets();
    }

    private void savePrice() {
        try {
            CommerceNetwork.setPrice(pos, Math.multiplyExact(Long.parseLong(priceBox.getValue()), 100L));
        } catch (ArithmeticException | NumberFormatException invalid) {
            feedback = Component.translatable("message.ducommerce.vending_box.invalid_price");
        }
    }

    private long total() {
        try { return priceCents <= 0 ? -1L : Math.multiplyExact(priceCents, buyCount); }
        catch (ArithmeticException overflow) { return -1L; }
    }

    private void updateButtons() {
        int max = Math.max(1, Math.min(64, Math.min(availableStock(), saleItem.isEmpty() ? 1 : saleItem.getMaxStackSize())));
        buyCount = Math.clamp(buyCount, 1, max);
        if (buyButton != null) buyButton.active = !pendingBuy && !saleItem.isEmpty()
            && availableStock() >= buyCount && total() > 0 && total() <= ClientBalance.get();
        if (minusButton != null) minusButton.active = !pendingBuy && buyCount > 1;
        if (plusButton != null) plusButton.active = !pendingBuy && buyCount < max;
        if (saveButton != null && priceBox != null) {
            try { saveButton.active = Math.multiplyExact(Long.parseLong(priceBox.getValue()), 100L) > 0; }
            catch (ArithmeticException | NumberFormatException invalid) { saveButton.active = false; }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (!ownerMode || (button != 0 && button != 1) || minecraft == null || minecraft.player == null) return false;
        if (!setup) {
            for (int index = 0; index < PAGE_SIZE; index++) {
                if (stockSlot(index).contains(mouseX, mouseY)) {
                    int slot = stockPage * PAGE_SIZE + index;
                    ItemStack stack = stock.get(slot);
                    if (!stack.isEmpty()) CommerceNetwork.withdrawStock(pos, slot, button == 1 ? 1 : Math.min(64, stack.getCount()));
                    return true;
                }
            }
        }
        for (int slot = 0; slot < 36; slot++) {
            if (inventorySlot(slot).contains(mouseX, mouseY)) {
                if (setup) CommerceNetwork.setSaleItem(pos, slot);
                else {
                    ItemStack stack = minecraft.player.getInventory().items.get(slot);
                    if (!stack.isEmpty()) CommerceNetwork.depositStock(pos, slot, button == 1 ? 1 : Math.min(64, stack.getCount()));
                }
                return true;
            }
        }
        return false;
    }

    private ItemStack hoveredItem(int mouseX, int mouseY) {
        if ((!ownerMode || setup) && saleSlot().contains(mouseX, mouseY)) return saleItem;
        if (ownerMode && !setup) {
            for (int i = 0; i < PAGE_SIZE; i++)
                if (stockSlot(i).contains(mouseX, mouseY)) return stock.get(stockPage * PAGE_SIZE + i);
        }
        if (ownerMode && minecraft != null && minecraft.player != null) {
            for (int i = 0; i < 36; i++)
                if (inventorySlot(i).contains(mouseX, mouseY)) return minecraft.player.getInventory().items.get(i);
        }
        return ItemStack.EMPTY;
    }

    private void renderSlot(GuiGraphics graphics, SlotRect rect, ItemStack stack, int mouseX, int mouseY) {
        graphics.fill(rect.x - 1, rect.y - 1, rect.x + SLOT, rect.y + SLOT, 0xFF373737);
        graphics.fill(rect.x, rect.y, rect.x + SLOT, rect.y + SLOT, 0xFFFFFFFF);
        graphics.fill(rect.x, rect.y, rect.x + SLOT - 1, rect.y + SLOT - 1, 0xFF8B8B8B);
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, rect.x + 1, rect.y + 1);
            graphics.renderItemDecorations(font, stack, rect.x + 1, rect.y + 1);
        }
        if (rect.contains(mouseX, mouseY)) graphics.fill(rect.x, rect.y, rect.x + SLOT, rect.y + SLOT, 0x80FFFFFF);
    }

    private SlotRect stockSlot(int index) {
        return new SlotRect(left + 8 + index % 9 * SLOT, top + 60 + index / 9 * SLOT);
    }

    private SlotRect inventorySlot(int slot) {
        return slot < 9 ? new SlotRect(left + 8 + slot * SLOT, top + 198)
            : new SlotRect(left + 8 + (slot - 9) % 9 * SLOT, top + 134 + (slot - 9) / 9 * SLOT);
    }

    private SlotRect saleSlot() { return new SlotRect(left + 8, top + (ownerMode ? 60 : 44)); }
    private Component itemName() { return saleItem.isEmpty() ? tr("no_item") : saleItem.getHoverName(); }
    private int availableStock() {
        return stock.stream().filter(stack -> !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, saleItem))
            .mapToInt(ItemStack::getCount).sum();
    }

    private static List<ItemStack> normalizeStock(List<ItemStack> input) {
        List<ItemStack> result = new ArrayList<>(VendingBoxBlockEntity.STOCK_SIZE);
        for (int i = 0; i < VendingBoxBlockEntity.STOCK_SIZE; i++)
            result.add(i < input.size() ? input.get(i).copy() : ItemStack.EMPTY);
        return result;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.ducommerce.vending_box." + key, args);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private record SlotRect(int x, int y) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + SLOT && mouseY >= y && mouseY < y + SLOT;
        }
    }
}
