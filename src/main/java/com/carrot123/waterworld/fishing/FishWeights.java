package com.carrot123.waterworld.fishing;

import java.util.List;
import java.util.ListIterator;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class FishWeights {
    public static final TagKey<Item> WEIGHABLE_FISH = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("waterworld", "weighable_fish"));
    private static final String WEIGHT = "WaterWorldFishWeight";
    private static final int MAX_WEIGHT = 10000;
    private static final double RATE = 0.001D;
    private static final double TRUNCATED_MASS = -Math.expm1(-RATE * MAX_WEIGHT);

    private FishWeights() {
    }

    public static int getWeight(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (!stack.is(WEIGHABLE_FISH) || tag == null || !tag.contains(WEIGHT, Tag.TAG_INT)) {
            return 0;
        }
        int weight = tag.getInt(WEIGHT);
        return weight >= 1 && weight <= MAX_WEIGHT ? weight : 0;
    }

    public static void weighCatch(List<ItemStack> drops, RandomSource random) {
        ListIterator<ItemStack> iterator = drops.listIterator();
        while (iterator.hasNext()) {
            ItemStack caught = iterator.next();
            if (caught.isEmpty() || !caught.is(WEIGHABLE_FISH) || getWeight(caught) != 0) {
                continue;
            }
            if (caught.getCount() == 1) {
                caught.getOrCreateTag().putInt(WEIGHT, randomWeight(random));
                continue;
            }
            iterator.set(weighedFish(caught, random));
            for (int i = 1; i < caught.getCount(); i++) {
                iterator.add(weighedFish(caught, random));
            }
        }
    }

    private static ItemStack weighedFish(ItemStack caught, RandomSource random) {
        ItemStack fish = caught.copyWithCount(1);
        fish.getOrCreateTag().putInt(WEIGHT, randomWeight(random));
        return fish;
    }

    private static int randomWeight(RandomSource random) {
        return Mth.clamp(1 + (int) Math.floor(-Math.log1p(-random.nextDouble() * TRUNCATED_MASS) / RATE),
                1, MAX_WEIGHT);
    }

    public static String format(int weight) {
        int fractions = weight % 100;
        return weight / 100 + "." + (fractions < 10 ? "0" : "") + fractions;
    }

    public static int getSellPrice(int weight) {
        if (weight < 1 || weight > MAX_WEIGHT) {
            return 0;
        }
        if (weight < 1000) {
            return Math.max(1, weight / 50);
        }
        return weight / 100 * (weight < 5000 ? 2 : 3);
    }
}
