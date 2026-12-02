package com.carrot123.waterworld.client.screen;

import com.carrot123.waterworld.blockentity.LuckyRouletteBlockEntity;
import com.carrot123.waterworld.client.renderer.RouletteVisual;
import com.carrot123.waterworld.menu.LuckyRouletteMenu;
import com.carrot123.waterworld.registry.ModMenus;
import com.carrot123.waterworld.roulette.RouletteRules;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LuckyRouletteScreen extends AbstractContainerScreen<LuckyRouletteMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("waterworld", "textures/gui/lucky_roulette.png");
    private static final String TEXT = "roulette.waterworld.";
    private static final int WHEEL_SIZE = 106;
    private static final int BALL_SIZE = 6;
    private final Inventory inventory;
    private final Button[] currencyButtons = new Button[RouletteRules.CURRENCIES.size()];
    private final Button[] stakeButtons = new Button[RouletteRules.STAKES.size()];
    private final Button[] colorButtons = new Button[RouletteRules.COLORS.size()];
    private int currency = -1;
    private int stake = -1;
    private int color = -1;
    private Button start;
    private Button claim;

    public LuckyRouletteScreen(LuckyRouletteMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.inventory = inventory;
        imageWidth = 244;
        imageHeight = 226;
        inventoryLabelX = 42;
        inventoryLabelY = 136;
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModMenus.LUCKY_ROULETTE.get(), LuckyRouletteScreen::new));
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        for (int index = 0; index < currencyButtons.length; index++) {
            int choice = index;
            currencyButtons[index] = addRenderableWidget(Button.builder(Component.empty(), button -> {
                currency = choice;
                refresh();
            }).bounds(leftPos + 130 + index * 26, topPos + 24, 22, 22)
                    .tooltip(Tooltip.create(RouletteRules.CURRENCIES.get(index).getDescription())).build());
        }
        for (int index = 0; index < stakeButtons.length; index++) {
            int choice = index;
            stakeButtons[index] = addRenderableWidget(Button.builder(Component.literal(RouletteRules.STAKES.get(index).toString()),
                    button -> {
                        stake = choice;
                        refresh();
                    }).bounds(leftPos + 130 + index * 21, topPos + 65, 20, 18).build());
        }
        for (int index = 0; index < colorButtons.length; index++) {
            int choice = index;
            RouletteRules.Color value = RouletteRules.COLORS.get(index);
            Component label = Component.translatable(TEXT + "color_button",
                    Component.translatable(value.translationKey() + ".short"), value.multiplier());
            colorButtons[index] = addRenderableWidget(Button.builder(label, button -> {
                color = choice;
                refresh();
            }).bounds(leftPos + 116 + index * 41, topPos + 88, 40, 18).build());
        }
        start = addRenderableWidget(Button.builder(Component.translatable(TEXT + "start"), button -> {
            if (ready()) {
                send(RouletteRules.action(currency, stake, color));
            }
        }).bounds(leftPos + 130, topPos + 123, 48, 18).build());
        claim = addRenderableWidget(Button.builder(Component.translatable(TEXT + "claim", 0),
                button -> send(RouletteRules.CLAIM_ACTION)).bounds(leftPos + 181, topPos + 123, 57, 18).build());
        refresh();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private boolean ready() {
        return currency >= 0 && stake >= 0 && color >= 0 && !menu.busy() && owned() >= RouletteRules.STAKES.get(stake);
    }

    private int owned() {
        return currency < 0 ? 0 : RouletteRules.count(inventory, RouletteRules.CURRENCIES.get(currency));
    }

    private void refresh() {
        start.active = ready();
        claim.visible = menu.pending() > 0;
        claim.active = claim.visible;
        if (claim.visible && menu.pendingCurrency() >= 0 && menu.pendingCurrency() < RouletteRules.CURRENCIES.size()) {
            claim.setMessage(Component.translatable(TEXT + "claim", menu.pending()));
            claim.setTooltip(Tooltip.create(RouletteRules.CURRENCIES.get(menu.pendingCurrency()).getDescription()));
        }
    }

    private void send(int operation) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, operation);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        LuckyRouletteBlockEntity core = minecraft.level != null
                && minecraft.level.getBlockEntity(menu.anchor()) instanceof LuckyRouletteBlockEntity loaded ? loaded : null;
        RouletteVisual visual = RouletteVisual.sample(core, partialTick);
        int centerX = leftPos + 62;
        int centerY = topPos + 71;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(visual.wheelAngle()));
        RenderSystem.enableBlend();
        graphics.blit(RouletteVisual.WHEEL, -WHEEL_SIZE / 2, -WHEEL_SIZE / 2,
                WHEEL_SIZE, WHEEL_SIZE, 0, 0, 128, 128, 128, 128);
        graphics.pose().popPose();

        graphics.pose().pushPose();
        graphics.pose().translate(centerX + visual.ballX(WHEEL_SIZE / 2.0F),
                centerY + visual.ballZ(WHEEL_SIZE / 2.0F), 1);
        graphics.blit(RouletteVisual.BALL, -BALL_SIZE / 2, -BALL_SIZE / 2,
                BALL_SIZE, BALL_SIZE, 0, 0, 8, 8, 8, 8);
        RenderSystem.disableBlend();
        graphics.pose().popPose();

        if (core != null && core.animationPocket() >= 0) {
            graphics.drawCenteredString(font, Component.translatable(TEXT + "spinning"), centerX, topPos + 126, 0xFFFFFFFF);
        } else if (core != null && core.lastPocket() >= 0) {
            RouletteRules.Color result = RouletteRules.colorOf(core.lastPocket());
            graphics.drawCenteredString(font, Component.translatable(TEXT + "result", core.lastPocket(),
                    Component.translatable(result.translationKey())), centerX, topPos + 126, result.textColor());
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (currency >= 0) {
            graphics.drawString(font, Component.translatable(TEXT + "owned", owned()), 131, 50, 0x404040, false);
        }
        if (stake >= 0 && color >= 0) {
            int amount = RouletteRules.STAKES.get(stake);
            int payout = amount * RouletteRules.COLORS.get(color).multiplier();
            graphics.drawString(font, Component.translatable(TEXT + "bet_and_return", amount, payout),
                    130, 111, 0x404040, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        for (int index = 0; index < currencyButtons.length; index++) {
            Button button = currencyButtons[index];
            graphics.renderItem(new ItemStack(RouletteRules.CURRENCIES.get(index)), button.getX() + 3, button.getY() + 3);
        }
        if (currency >= 0) {
            mark(graphics, currencyButtons[currency], 0xFFFFD887);
        }
        if (stake >= 0) {
            mark(graphics, stakeButtons[stake], 0xFFFFD887);
        }
        for (int index = 0; index < colorButtons.length; index++) {
            Button button = colorButtons[index];
            int tint = RouletteRules.COLORS.get(index).textColor();
            graphics.fill(button.getX() + 4, button.getY() + 15, button.getX() + button.getWidth() - 4, button.getY() + 16, tint);
            if (index == color) {
                mark(graphics, button, tint);
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    private static void mark(GuiGraphics graphics, Button button, int tint) {
        graphics.renderOutline(button.getX(), button.getY(), button.getWidth(), button.getHeight(), tint);
    }
}
