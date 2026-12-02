package com.carrot123.waterworld.client.screen;

import com.carrot123.waterworld.menu.TerminalTrade;
import com.carrot123.waterworld.menu.TradingTerminalMenu;
import com.carrot123.waterworld.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TradingTerminalScreen extends AbstractContainerScreen<TradingTerminalMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("waterworld", "textures/gui/trading_terminal.png");
    private static final ResourceLocation SCROLLBAR_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/creative_inventory/tabs.png");
    private static final List<TerminalTrade> PURCHASE_ROWS = List.of(TerminalTrade.SCRATCH_CARD,
            TerminalTrade.DIAMOND_SCRATCH_CARD, TerminalTrade.NETHERITE_SCRATCH_CARD,
            TerminalTrade.NETHER_STAR_SCRATCH_CARD, TerminalTrade.TITANIUM_ALLOY, TerminalTrade.LUCKY_ROULETTE);
    private static final List<TerminalTrade> EXCHANGE_ROWS = List.of(
            TerminalTrade.EMERALD_TO_DIAMOND, TerminalTrade.DIAMOND_TO_SCRAP, TerminalTrade.SCRAP_TO_STAR);
    private static final List<TerminalTrade> REVERSE_ROWS = List.of(
            TerminalTrade.DIAMOND_TO_EMERALD, TerminalTrade.SCRAP_TO_DIAMOND, TerminalTrade.STAR_TO_SCRAP);
    private static final int COST_X = 88;
    private static final int REWARD_X = 124;
    private static final int VISIBLE_ROWS = 3;
    private static final int MAX_PURCHASE_OFFSET = PURCHASE_ROWS.size() - VISIBLE_ROWS;
    private static final int SCROLLBAR_X = 226;
    private static final int SCROLLBAR_Y = 26;
    private static final int SCROLLBAR_WIDTH = 12;
    private static final int SCROLLBAR_HEIGHT = 72;
    private static final int SCROLLBAR_THUMB_HEIGHT = 15;
    private final List<ActionButton> actionButtons = new ArrayList<>();
    private Button buyTab;
    private Button exchangeTab;
    private boolean exchange;
    private int purchaseOffset;
    private boolean scrolling;

    public TradingTerminalScreen(TradingTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 244;
        imageHeight = 198;
        inventoryLabelX = 42;
        inventoryLabelY = 103;
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModMenus.TRADING_TERMINAL.get(), TradingTerminalScreen::new));
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        buyTab = addRenderableWidget(Button.builder(Component.translatable("trading.waterworld.buy"), button -> setPage(false))
                .bounds(leftPos + 8, topPos + 26, 66, 20).build());
        exchangeTab = addRenderableWidget(Button.builder(Component.translatable("trading.waterworld.exchange"), button -> setPage(true))
                .bounds(leftPos + 8, topPos + 53, 66, 20).build());
        actionButtons.clear();
        for (int row = 0; row < PURCHASE_ROWS.size(); row++) {
            addTradeButton(PURCHASE_ROWS.get(row), "buy", false, row, 148, 74);
        }
        for (int row = 0; row < EXCHANGE_ROWS.size(); row++) {
            addTradeButton(EXCHANGE_ROWS.get(row), "forward", true, row, 148, 43);
            addTradeButton(REVERSE_ROWS.get(row), "reverse", true, row, 193, 43);
        }
        updateButtons();
    }

    private void addTradeButton(TerminalTrade trade, String label, boolean exchangePage, int row, int x, int width) {
        Button button = addRenderableWidget(Button.builder(Component.translatable("trading.waterworld." + label),
                widget -> {
                    if (minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, trade.id());
                    }
                }).bounds(leftPos + x, topPos + rowY(row) - 2, width, 20).build());
        actionButtons.add(new ActionButton(trade, button, exchangePage, row));
    }

    private void setPage(boolean exchangePage) {
        exchange = exchangePage;
        scrolling = false;
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        buyTab.active = exchange;
        exchangeTab.active = !exchange;
        for (ActionButton action : actionButtons) {
            int visibleRow = action.exchangePage ? action.row : action.row - purchaseOffset;
            action.button.visible = action.exchangePage == exchange && visibleRow >= 0 && visibleRow < VISIBLE_ROWS;
            if (action.button.visible) {
                action.button.setY(topPos + rowY(visibleRow) - 2);
            }
            action.failure = action.button.visible ? menu.tradeFailure(action.trade) : null;
            action.button.active = action.button.visible && action.failure == null;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!exchange && delta != 0 && mouseX >= leftPos + 81 && mouseX < leftPos + imageWidth
                && mouseY >= topPos + SCROLLBAR_Y && mouseY < topPos + SCROLLBAR_Y + SCROLLBAR_HEIGHT) {
            setPurchaseOffset(purchaseOffset + (delta > 0 ? -1 : 1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!exchange && button == 0 && mouseX >= leftPos + SCROLLBAR_X
                && mouseX < leftPos + SCROLLBAR_X + SCROLLBAR_WIDTH && mouseY >= topPos + SCROLLBAR_Y
                && mouseY < topPos + SCROLLBAR_Y + SCROLLBAR_HEIGHT) {
            scrolling = true;
            scrollTo(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (scrolling && button == 0) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (scrolling && button == 0) {
            scrolling = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void scrollTo(double mouseY) {
        double position = (mouseY - topPos - SCROLLBAR_Y - SCROLLBAR_THUMB_HEIGHT / 2.0)
                / (SCROLLBAR_HEIGHT - SCROLLBAR_THUMB_HEIGHT);
        setPurchaseOffset((int) Math.round(position * MAX_PURCHASE_OFFSET));
    }

    private void setPurchaseOffset(int offset) {
        int clamped = Mth.clamp(offset, 0, MAX_PURCHASE_OFFSET);
        if (clamped != purchaseOffset) {
            purchaseOffset = clamped;
            updateButtons();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        for (ActionButton action : actionButtons) {
            Button button = action.button;
            if (button.visible && action.failure != null
                    && mouseX >= button.getX() && mouseX < button.getX() + button.getWidth()
                    && mouseY >= button.getY() && mouseY < button.getY() + button.getHeight()) {
                graphics.renderTooltip(font, action.failure, mouseX, mouseY);
                return;
            }
        }
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            TerminalTrade trade = displayedTrade(row);
            if (isHovering(COST_X - 1, rowY(row) - 1, 18, 18, mouseX, mouseY)) {
                graphics.renderTooltip(font, trade.cost(), mouseX, mouseY);
                return;
            }
            if (isHovering(REWARD_X - 1, rowY(row) - 1, 18, 18, mouseX, mouseY)) {
                graphics.renderTooltip(font, trade.reward(), mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            TerminalTrade trade = displayedTrade(row);
            int y = topPos + rowY(row);
            drawDisplayItem(graphics, trade.cost(), leftPos + COST_X, y);
            drawDisplayItem(graphics, trade.reward(), leftPos + REWARD_X, y);
            graphics.blit(TEXTURE, leftPos + 109, y + 4, exchange ? 30 : 19, 200, 10, 8);
        }
        if (!exchange) {
            int x = leftPos + SCROLLBAR_X;
            int y = topPos + SCROLLBAR_Y;
            graphics.fill(x, y, x + SCROLLBAR_WIDTH, y + SCROLLBAR_HEIGHT, 0xFF8B8B8B);
            graphics.renderOutline(x, y, SCROLLBAR_WIDTH, SCROLLBAR_HEIGHT, 0xFF555555);
            int thumbY = y + purchaseOffset * (SCROLLBAR_HEIGHT - SCROLLBAR_THUMB_HEIGHT) / MAX_PURCHASE_OFFSET;
            graphics.blit(SCROLLBAR_TEXTURE, x, thumbY, 232, 0, SCROLLBAR_WIDTH, SCROLLBAR_THUMB_HEIGHT);
        }
    }

    private TerminalTrade displayedTrade(int row) {
        return exchange ? EXCHANGE_ROWS.get(row) : PURCHASE_ROWS.get(purchaseOffset + row);
    }

    private void drawDisplayItem(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.blit(TEXTURE, x - 1, y - 1, 0, 200, 18, 18);
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(font, stack, x, y, Integer.toString(stack.getCount()));
    }

    private static int rowY(int row) {
        return 28 + row * 27;
    }

    private static final class ActionButton {
        private final TerminalTrade trade;
        private final Button button;
        private final boolean exchangePage;
        private final int row;
        private Component failure;

        private ActionButton(TerminalTrade trade, Button button, boolean exchangePage, int row) {
            this.trade = trade;
            this.button = button;
            this.exchangePage = exchangePage;
            this.row = row;
        }
    }
}
