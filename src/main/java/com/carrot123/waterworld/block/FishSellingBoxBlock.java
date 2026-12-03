package com.carrot123.waterworld.block;

import com.carrot123.waterworld.fishing.FishWeights;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

public final class FishSellingBoxBlock extends HorizontalDirectionalBlock {
    private final Map<ServerPlayer, Integer> lastSale = new WeakHashMap<>();

    public FishSellingBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack fish = player.getItemInHand(hand);
        int weight = FishWeights.getWeight(fish);
        if (weight == 0) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer seller)
                || !seller.isAlive() || seller.isSpectator()) {
            return InteractionResult.PASS;
        }
        int tick = server.getServer().getTickCount();
        if (Integer.valueOf(tick).equals(lastSale.get(seller))) {
            return InteractionResult.CONSUME;
        }
        lastSale.put(seller, tick);
        int price = FishWeights.getSellPrice(weight);
        fish.shrink(1);
        for (int remaining = price; remaining > 0;) {
            int count = Math.min(remaining, Items.EMERALD.getMaxStackSize());
            ItemStack emeralds = new ItemStack(Items.EMERALD, count);
            seller.getInventory().add(emeralds);
            if (!emeralds.isEmpty()) {
                seller.drop(emeralds, false);
            }
            remaining -= count;
        }
        server.playSound(null, pos, SoundEvents.VILLAGER_YES, SoundSource.BLOCKS, 1.0F, 1.0F);
        seller.displayClientMessage(Component.translatable("message.waterworld.fish_selling_box.sold",
                FishWeights.format(weight), price), true);
        return InteractionResult.CONSUME;
    }
}
