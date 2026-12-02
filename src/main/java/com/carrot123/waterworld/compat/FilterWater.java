package com.carrot123.waterworld.compat;

import com.carrot123.waterworld.item.BigKettleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

public final class FilterWater {
    private FilterWater() {
    }

    public static boolean isWaterContainer(ItemStack stack) {
        return BigKettleItem.containsUncleanWater(stack) || stack.is(Items.WATER_BUCKET)
                || (stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER);
    }

    public static ItemStack purifiedOutput(ItemStack input) {
        if (BigKettleItem.containsUncleanWater(input)) {
            return BigKettleItem.purifiedOutput(input);
        }
        if (!isWaterContainer(input) || !ThirstAccess.isSupported()) {
            return ItemStack.EMPTY;
        }
        return ThirstWaterPurity.purify(input);
    }
}
