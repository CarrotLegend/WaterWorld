package com.carrot123.waterworld.item;

import com.carrot123.waterworld.compat.ThirstAccess;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class BigKettleItem extends Item {
    private static final String WATER_STATE = "WaterState";
    private static final String DRINK_USES = "DrinkUses";
    private static final String TOOLTIP = "tooltip.waterworld.big_kettle.";
    private static final int EMPTY = 0;
    private static final int UNCLEAN = 1;
    private static final int CLEAN = 2;
    private static final int MAX_USES = 8;

    public BigKettleItem(Properties properties) {
        super(properties);
    }

    public static boolean containsUncleanWater(ItemStack stack) {
        return stack.getItem() instanceof BigKettleItem && state(stack) == UNCLEAN;
    }

    public static ItemStack purifiedOutput(ItemStack input) {
        ItemStack output = input.copyWithCount(1);
        CompoundTag tag = output.getOrCreateTag();
        tag.putInt(WATER_STATE, CLEAN);
        tag.putInt(DRINK_USES, MAX_USES);
        return output;
    }

    private static int state(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return EMPTY;
        }
        int value = tag.getInt(WATER_STATE);
        if (value == UNCLEAN || (value == CLEAN && remainingUses(stack) > 0)) {
            return value;
        }
        return EMPTY;
    }

    private static int remainingUses(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getInt(DRINK_USES), 0, MAX_USES);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) {
            return InteractionResultHolder.pass(stack);
        }
        return switch (state(stack)) {
            case EMPTY -> fill(level, player, stack);
            case CLEAN -> {
                if (!ThirstAccess.isSupported() || (player instanceof ServerPlayer serverPlayer
                        && !ThirstAccess.canDrink(serverPlayer))) {
                    if (!level.isClientSide) {
                        player.displayClientMessage(Component.translatable(TOOLTIP + "requires_thirst"), true);
                    }
                    yield InteractionResultHolder.fail(stack);
                }
                yield ItemUtils.startUsingInstantly(level, player, hand);
            }
            default -> InteractionResultHolder.pass(stack);
        };
    }

    private static InteractionResultHolder<ItemStack> fill(Level level, Player player, ItemStack stack) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos pos = hit.getBlockPos();
        if (!level.getBlockState(pos).is(Blocks.WATER) || !level.getFluidState(pos).isSource()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(hit.getDirection()), hit.getDirection(), stack)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            stack.getOrCreateTag().putInt(WATER_STATE, UNCLEAN);
            stack.removeTagKey(DRINK_USES);
            player.getInventory().setChanged();
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return state(stack) == CLEAN ? UseAnim.DRINK : UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return state(stack) == CLEAN ? 32 : 0;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || state(stack) != CLEAN) {
            return stack;
        }
        if (!ThirstAccess.drink(player, 4)) {
            player.displayClientMessage(Component.translatable(TOOLTIP + "requires_thirst"), true);
            return stack;
        }
        int uses = remainingUses(stack) - 1;
        if (uses == 0) {
            stack.removeTagKey(WATER_STATE);
            stack.removeTagKey(DRINK_USES);
        } else {
            stack.getOrCreateTag().putInt(DRINK_USES, uses);
        }
        player.getInventory().setChanged();
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        return switch (state(stack)) {
            case UNCLEAN -> Component.translatable(getDescriptionId() + ".unclean");
            case CLEAN -> Component.translatable(getDescriptionId() + ".clean");
            default -> super.getName(stack);
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        switch (state(stack)) {
            case UNCLEAN -> tooltip.add(Component.translatable(TOOLTIP + "unclean"));
            case CLEAN -> {
                tooltip.add(Component.translatable(TOOLTIP + "clean"));
                tooltip.add(Component.translatable(TOOLTIP + "uses", remainingUses(stack), MAX_USES));
                if (!ThirstAccess.isSupported()) {
                    tooltip.add(Component.translatable(TOOLTIP + "requires_thirst"));
                }
            }
            default -> tooltip.add(Component.translatable(TOOLTIP + "empty"));
        }
    }
}
