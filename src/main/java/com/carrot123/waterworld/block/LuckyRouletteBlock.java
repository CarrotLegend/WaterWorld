package com.carrot123.waterworld.block;

import com.carrot123.waterworld.blockentity.LuckyRouletteBlockEntity;
import com.carrot123.waterworld.menu.LuckyRouletteMenu;
import com.carrot123.waterworld.registry.ModBlockEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

public final class LuckyRouletteBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    public static final int PART_COUNT = 4;
    private static final VoxelShape[][] SHAPES = makeShapes();

    public LuckyRouletteBlock(Properties properties) {
        super(properties.pushReaction(PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    public static BlockPos partPosition(BlockPos root, Direction facing, int part) {
        return root.relative(facing.getClockWise(), part % 2).relative(facing.getOpposite(), part / 2);
    }

    public static BlockPos rootPosition(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        int part = state.getValue(PART);
        return pos.relative(facing.getCounterClockWise(), part % 2).relative(facing, part / 2);
    }

    private static VoxelShape[][] makeShapes() {
        VoxelShape[][] shapes = new VoxelShape[4][PART_COUNT];
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Direction across = facing.getClockWise();
            Direction back = facing.getOpposite();
            for (int part = 0; part < PART_COUNT; part++) {
                int x = part % 2 == 0 ? 2 : 11;
                int z = part / 2 == 0 ? 2 : 11;
                int ax = 8 + (x - 8) * across.getStepX() + (z - 8) * back.getStepX();
                int bx = 8 + (x - 5) * across.getStepX() + (z - 5) * back.getStepX();
                int az = 8 + (x - 8) * across.getStepZ() + (z - 8) * back.getStepZ();
                int bz = 8 + (x - 5) * across.getStepZ() + (z - 5) * back.getStepZ();
                shapes[facing.get2DDataValue()][part] = Shapes.or(Block.box(0, 11, 0, 16, 14, 16),
                        Block.box(Math.min(ax, bx), 0, Math.min(az, bz), Math.max(ax, bx), 11, Math.max(az, bz)));
            }
        }
        return shapes;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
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
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()][state.getValue(PART)];
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LuckyRouletteBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.LUCKY_ROULETTE.get(),
                LuckyRouletteBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof LuckyRouletteBlockEntity member) {
            LuckyRouletteBlockEntity core = member.completeCore();
            if (core != null) {
                NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                        (id, inventory, viewer) -> new LuckyRouletteMenu(id, inventory, core, member),
                        Component.translatable(getDescriptionId())), buffer -> buffer.writeBlockPos(core.getBlockPos()));
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return canRemove(level, pos) ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
                                       FluidState fluid) {
        return canRemove(level, pos) && super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return canRemove(level, pos) && super.canEntityDestroy(state, level, pos, entity);
    }

    @Override
    public boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return canRemove(level, pos) && super.canDropFromExplosion(state, level, pos, explosion);
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (canRemove(level, pos)) {
            super.onBlockExploded(state, level, pos, explosion);
        }
    }

    private static boolean canRemove(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LuckyRouletteBlockEntity member && member.canDismantle();
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof LuckyRouletteBlockEntity member
                && member.mayDrop()) {
            return super.getDrops(state, params);
        }
        return List.of();
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (state != replacement && level instanceof ServerLevel server && !level.restoringBlockSnapshots
                && level.getBlockEntity(pos) instanceof LuckyRouletteBlockEntity member) {
            member.dismantle(server, state);
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
}
