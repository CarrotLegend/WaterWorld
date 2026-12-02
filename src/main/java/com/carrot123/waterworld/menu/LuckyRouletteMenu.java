package com.carrot123.waterworld.menu;

import com.carrot123.waterworld.blockentity.LuckyRouletteBlockEntity;
import com.carrot123.waterworld.registry.ModBlocks;
import com.carrot123.waterworld.registry.ModMenus;
import com.carrot123.waterworld.roulette.RouletteRules;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class LuckyRouletteMenu extends AbstractContainerMenu {
    private static final int HOTBAR_START = 27;
    private final Inventory inventory;
    private final BlockPos anchor;
    private final LuckyRouletteBlockEntity core;
    private final LuckyRouletteBlockEntity openedPart;
    private final ContainerData data;

    public LuckyRouletteMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), null, null);
    }

    public LuckyRouletteMenu(int id, Inventory inventory, LuckyRouletteBlockEntity core, LuckyRouletteBlockEntity openedPart) {
        this(id, inventory, core.getBlockPos(), core, openedPart);
    }

    private LuckyRouletteMenu(int id, Inventory inventory, BlockPos anchor, @Nullable LuckyRouletteBlockEntity core,
                              @Nullable LuckyRouletteBlockEntity openedPart) {
        super(ModMenus.LUCKY_ROULETTE.get(), id);
        this.inventory = inventory;
        this.anchor = anchor;
        this.core = core;
        this.openedPart = openedPart;
        this.data = core == null ? new SimpleContainerData(3) : new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> core.busy() ? 1 : 0;
                    case 1 -> core.pendingFor(inventory.player.getUUID());
                    case 2 -> core.pendingCurrencyFor(inventory.player.getUUID());
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
        addDataSlots(data);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 42 + col * 18, 146 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 42 + col * 18, 204));
        }
    }

    public BlockPos anchor() {
        return anchor;
    }

    public boolean busy() {
        return data.get(0) != 0;
    }

    public int pending() {
        return data.get(1);
    }

    public int pendingCurrency() {
        return data.get(2);
    }

    @Override
    public boolean stillValid(Player player) {
        if (player != inventory.player || player.isSpectator()) {
            return false;
        }
        if (core == null || openedPart == null) {
            return player.level().isClientSide;
        }
        return player.level() == core.getLevel() && openedPart.completeCore() == core
                && stillValid(ContainerLevelAccess.create(player.level(), openedPart.getBlockPos()),
                        player, ModBlocks.LUCKY_ROULETTE.get());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer serverPlayer) || player.containerMenu != this || core == null || !stillValid(player)) {
            return false;
        }
        if (id == RouletteRules.CLAIM_ACTION) {
            boolean claimed = core.claim(serverPlayer);
            if (!claimed && pending() > 0) {
                player.displayClientMessage(Component.translatable("trading.waterworld.inventory_full"), true);
            }
            return claimed;
        }
        RouletteRules.Bet bet = RouletteRules.decode(id);
        return bet != null && core.start(serverPlayer, bet);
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
        boolean main = index < HOTBAR_START;
        if (!moveItemStackTo(stack, main ? HOTBAR_START : 0, main ? slots.size() : HOTBAR_START, false)) {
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
}
