package com.carrot123.waterworld.menu;

import com.carrot123.waterworld.registry.ModBlocks;
import com.carrot123.waterworld.registry.ModMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class TradingTerminalMenu extends AbstractContainerMenu {
    private static final int HOTBAR_START = 27;
    private final Inventory inventory;
    private final ContainerLevelAccess access;

    public TradingTerminalMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public TradingTerminalMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.TRADING_TERMINAL.get(), id);
        this.inventory = inventory;
        this.access = access;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 42 + col * 18, 115 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 42 + col * 18, 173));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return inventory.player == player && access.evaluate((level, pos) -> player.level() == level
                && level.hasChunkAt(pos) && stillValid(access, player, ModBlocks.TRADING_TERMINAL.get()), true);
    }

    public Component tradeFailure(TerminalTrade trade) {
        return simulate(trade).failure();
    }

    @Override
    public boolean clickMenuButton(Player player, int actionId) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        TerminalTrade trade = TerminalTrade.byId(actionId);
        if (player.containerMenu != this || player.isSpectator() || !stillValid(player) || trade == null) {
            player.displayClientMessage(Component.translatable("trading.waterworld.unavailable"), true);
            return false;
        }
        TradeResult result = simulate(trade);
        if (result.failure() != null) {
            player.displayClientMessage(result.failure(), true);
            return false;
        }
        for (int index = 0; index < result.stacks().length; index++) {
            ItemStack stack = result.stacks()[index];
            if (!ItemStack.matches(inventory.getItem(index), stack)) {
                inventory.setItem(index, stack);
            }
        }
        inventory.setChanged();
        serverPlayer.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.7F, 1.0F);
        return true;
    }

    private TradeResult simulate(TerminalTrade trade) {
        ItemStack[] stacks = new ItemStack[Inventory.INVENTORY_SIZE];
        ItemStack cost = trade.cost();
        int remainingCost = cost.getCount();
        for (int index = 0; index < stacks.length; index++) {
            ItemStack stack = inventory.getItem(index).copy();
            if (stack.is(cost.getItem()) && remainingCost > 0) {
                int taken = Math.min(stack.getCount(), remainingCost);
                stack.shrink(taken);
                remainingCost -= taken;
            }
            stacks[index] = stack.isEmpty() ? ItemStack.EMPTY : stack;
        }
        if (remainingCost > 0) {
            return new TradeResult(null, Component.translatable("trading.waterworld.insufficient_currency"));
        }

        ItemStack reward = trade.reward();
        for (ItemStack stack : stacks) {
            if (!reward.isEmpty() && ItemStack.isSameItemSameTags(stack, reward)) {
                int space = Math.min(inventory.getMaxStackSize(), stack.getMaxStackSize()) - stack.getCount();
                int amount = Math.min(Math.max(0, space), reward.getCount());
                stack.grow(amount);
                reward.shrink(amount);
            }
        }
        for (int index = 0; index < stacks.length && !reward.isEmpty(); index++) {
            if (stacks[index].isEmpty()) {
                int amount = Math.min(inventory.getMaxStackSize(), reward.getMaxStackSize());
                stacks[index] = reward.split(amount);
            }
        }
        if (!reward.isEmpty()) {
            return new TradeResult(null, Component.translatable("trading.waterworld.inventory_full"));
        }
        return new TradeResult(stacks, null);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int start = index < HOTBAR_START ? HOTBAR_START : 0;
        int end = index < HOTBAR_START ? slots.size() : HOTBAR_START;
        if (!moveItemStackTo(stack, start, end, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    private record TradeResult(ItemStack[] stacks, Component failure) {
    }
}
