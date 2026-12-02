package com.carrot123.waterworld.roulette;

import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class RouletteRules {
    public static final int POCKETS = 25;
    public static final int SPIN_TICKS = 100;
    public static final List<Item> CURRENCIES = List.of(Items.EMERALD, Items.DIAMOND, Items.NETHERITE_SCRAP, Items.NETHER_STAR);
    public static final List<Integer> STAKES = List.of(1, 5, 10, 32, 64);
    public static final List<Color> COLORS = List.of(Color.RED, Color.BLACK, Color.GREEN);
    public static final int CLAIM_ACTION = CURRENCIES.size() * STAKES.size() * COLORS.size();

    private RouletteRules() {
    }

    public static Color colorOf(int pocket) {
        return pocket == 0 ? Color.GREEN : (pocket & 1) == 1 ? Color.RED : Color.BLACK;
    }

    public static int action(int currency, int stake, int color) {
        return (currency * STAKES.size() + stake) * COLORS.size() + color;
    }

    public static Bet decode(int action) {
        if (action < 0 || action >= CLAIM_ACTION) {
            return null;
        }
        int pair = action / COLORS.size();
        return new Bet(pair / STAKES.size(), pair % STAKES.size(), action % COLORS.size());
    }

    public static int count(Inventory inventory, Item currency) {
        int total = 0;
        for (ItemStack stack : inventory.items) {
            if (stack.is(currency)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean debit(Inventory inventory, Item currency, int amount) {
        if (count(inventory, currency) < amount) {
            return false;
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE && amount > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(currency)) {
                int taken = Math.min(amount, stack.getCount());
                inventory.removeItem(slot, taken);
                amount -= taken;
            }
        }
        inventory.setChanged();
        return true;
    }

    public static int deliver(Inventory inventory, Item currency, int amount) {
        int remaining = amount;
        ItemStack reward = new ItemStack(currency);
        int limit = Math.min(inventory.getMaxStackSize(), reward.getMaxStackSize());
        for (ItemStack stack : inventory.items) {
            if (remaining == 0) {
                break;
            }
            if (ItemStack.isSameItemSameTags(stack, reward)) {
                int added = Math.min(Math.max(0, limit - stack.getCount()), remaining);
                stack.grow(added);
                remaining -= added;
            }
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE && remaining > 0; slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                int added = Math.min(limit, remaining);
                inventory.setItem(slot, new ItemStack(currency, added));
                remaining -= added;
            }
        }
        if (remaining != amount) {
            inventory.setChanged();
        }
        return remaining;
    }

    public enum Color {
        RED("red", 2, 0xFFFF7777),
        BLACK("black", 2, 0xFFE0E0E0),
        GREEN("green", 24, 0xFF75E994);

        private final String id;
        private final int multiplier;
        private final int textColor;

        Color(String id, int multiplier, int textColor) {
            this.id = id;
            this.multiplier = multiplier;
            this.textColor = textColor;
        }

        public String translationKey() {
            return "roulette.waterworld.color." + id;
        }

        public int multiplier() {
            return multiplier;
        }

        public int textColor() {
            return textColor;
        }
    }

    public record Bet(int currencyIndex, int stakeIndex, int colorIndex) {
        public Item currency() {
            return CURRENCIES.get(currencyIndex);
        }

        public int stake() {
            return STAKES.get(stakeIndex);
        }

        public Color color() {
            return COLORS.get(colorIndex);
        }

        public int payout() {
            return stake() * color().multiplier();
        }

        public int action() {
            return RouletteRules.action(currencyIndex, stakeIndex, colorIndex);
        }
    }
}
