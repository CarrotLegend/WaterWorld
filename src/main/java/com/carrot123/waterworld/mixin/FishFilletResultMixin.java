package com.carrot123.waterworld.mixin;

import com.carrot123.waterworld.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public abstract class FishFilletResultMixin {
    @Unique
    private static final ResourceLocation WATERWORLD_FILLET_SERIALIZER =
            ResourceLocation.fromNamespaceAndPath("aquaculture", "crafting_special_fish_fillet");
    @Unique
    private static final TagKey<Item> WATERWORLD_KNIVES = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("forge", "tools/knives"));

    @Shadow @Final private CraftingContainer craftSlots;

    @Unique private int waterworld$fishSlot;
    @Unique @Nullable private ItemStack waterworld$beforeCut;

    @Inject(method = "onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), require = 1, allow = 1)
    private void waterworld$captureFilletInput(Player player, ItemStack result, CallbackInfo ci) {
        waterworld$beforeCut = null;
        if (!(player instanceof ServerPlayer serverPlayer) || !ModList.get().isLoaded("aquaculture")) {
            return;
        }
        CraftingRecipe recipe = serverPlayer.serverLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, craftSlots, serverPlayer.serverLevel()).orElse(null);
        if (recipe == null || !WATERWORLD_FILLET_SERIALIZER.equals(ForgeRegistries.RECIPE_SERIALIZERS.getKey(recipe.getSerializer()))) {
            return;
        }
        int fishSlot = -1;
        boolean hasKnife = false;
        for (int slot = 0; slot < craftSlots.getContainerSize(); slot++) {
            ItemStack ingredient = craftSlots.getItem(slot);
            if (ingredient.isEmpty()) {
                continue;
            }
            if (ingredient.is(WATERWORLD_KNIVES)) {
                hasKnife = true;
            } else if (fishSlot < 0) {
                fishSlot = slot;
            } else {
                return;
            }
        }
        if (hasKnife && fishSlot >= 0) {
            waterworld$fishSlot = fishSlot;
            waterworld$beforeCut = craftSlots.getItem(fishSlot).copy();
        }
    }

    @Inject(method = "onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("RETURN"), require = 1, allow = 1)
    private void waterworld$giveFishSkin(Player player, ItemStack result, CallbackInfo ci) {
        ItemStack before = waterworld$beforeCut;
        waterworld$beforeCut = null;
        if (before == null || !(player instanceof ServerPlayer)) {
            return;
        }
        ItemStack after = craftSlots.getItem(waterworld$fishSlot);
        int expectedCount = before.getCount() - 1;
        if (expectedCount == 0 ? !after.isEmpty()
                : after.getCount() != expectedCount || !ItemStack.isSameItemSameTags(before, after)) {
            return;
        }
        ItemStack skin = new ItemStack(ModItems.FISH_SKIN.get());
        if (!player.getInventory().add(skin)) {
            player.drop(skin, false);
        }
    }
}
