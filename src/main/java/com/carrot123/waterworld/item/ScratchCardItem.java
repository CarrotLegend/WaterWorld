package com.carrot123.waterworld.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class ScratchCardItem extends Item {
    private static final int[] PAYOUTS = {2, 5, 10, 15, 20};
    private final Item currency;

    public ScratchCardItem(Item currency, Properties properties) {
        super(properties);
        this.currency = currency;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack card = player.getItemInHand(hand);
        if (!card.is(this) || player.isSpectator()) {
            return InteractionResultHolder.pass(card);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            int payout = PAYOUTS[level.getRandom().nextInt(PAYOUTS.length)];
            player.setItemInHand(hand, card.copyWithCount(card.getCount() - 1));
            player.getInventory().placeItemBackInInventory(new ItemStack(currency, payout));
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.displayClientMessage(Component.translatable("item.waterworld.scratch_card.payout",
                    payout, currency.getDescription()), true);
            serverPlayer.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(card, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.waterworld.scratch_card.possible_payouts",
                currency.getDescription(), PAYOUTS[0], PAYOUTS[1], PAYOUTS[2], PAYOUTS[3], PAYOUTS[4]));
    }
}
