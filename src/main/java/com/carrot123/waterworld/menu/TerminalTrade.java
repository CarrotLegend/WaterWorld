package com.carrot123.waterworld.menu;

import com.carrot123.waterworld.registry.ModBlocks;
import com.carrot123.waterworld.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum TerminalTrade {
    SCRATCH_CARD(0, Items.EMERALD, 10, ModItems.SCRATCH_CARD, 1),
    TITANIUM_ALLOY(1, Items.NETHER_STAR, 2, ModItems.TITANIUM_ALLOY_INGOT, 1),
    EMERALD_TO_DIAMOND(2, Items.EMERALD, 64, () -> Items.DIAMOND, 1),
    DIAMOND_TO_EMERALD(3, Items.DIAMOND, 1, () -> Items.EMERALD, 64),
    DIAMOND_TO_SCRAP(4, Items.DIAMOND, 64, () -> Items.NETHERITE_SCRAP, 1),
    SCRAP_TO_DIAMOND(5, Items.NETHERITE_SCRAP, 1, () -> Items.DIAMOND, 64),
    SCRAP_TO_STAR(6, Items.NETHERITE_SCRAP, 64, () -> Items.NETHER_STAR, 1),
    STAR_TO_SCRAP(7, Items.NETHER_STAR, 1, () -> Items.NETHERITE_SCRAP, 64),
    DIAMOND_SCRATCH_CARD(8, Items.DIAMOND, 10, ModItems.DIAMOND_SCRATCH_CARD, 1),
    NETHERITE_SCRATCH_CARD(9, Items.NETHERITE_SCRAP, 10, ModItems.NETHERITE_SCRATCH_CARD, 1),
    NETHER_STAR_SCRATCH_CARD(10, Items.NETHER_STAR, 10, ModItems.NETHER_STAR_SCRATCH_CARD, 1),
    LUCKY_ROULETTE(11, Items.DIAMOND, 20, () -> ModBlocks.LUCKY_ROULETTE.get().asItem(), 1);

    private static final TerminalTrade[] TRADES = values();
    private final int id;
    private final Item cost;
    private final int costCount;
    private final Supplier<Item> reward;
    private final int rewardCount;

    TerminalTrade(int id, Item cost, int costCount, Supplier<Item> reward, int rewardCount) {
        this.id = id;
        this.cost = cost;
        this.costCount = costCount;
        this.reward = reward;
        this.rewardCount = rewardCount;
    }

    public static TerminalTrade byId(int id) {
        for (TerminalTrade trade : TRADES) {
            if (trade.id == id) {
                return trade;
            }
        }
        return null;
    }

    public int id() {
        return id;
    }

    public ItemStack cost() {
        return new ItemStack(cost, costCount);
    }

    public ItemStack reward() {
        return new ItemStack(reward.get(), rewardCount);
    }
}
