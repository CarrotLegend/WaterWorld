package com.carrot123.waterworld.blockentity;

import com.carrot123.waterworld.block.LuckyRouletteBlock;
import com.carrot123.waterworld.registry.ModBlockEntities;
import com.carrot123.waterworld.registry.ModSounds;
import com.carrot123.waterworld.roulette.RouletteRound;
import com.carrot123.waterworld.roulette.RouletteRules;
import com.carrot123.waterworld.roulette.RouletteSavedData;
import com.carrot123.waterworld.title.PlayerTitles;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

public final class LuckyRouletteBlockEntity extends BlockEntity {
    private UUID machine;
    private RouletteRound round;
    private int lastPocket = -1;
    private boolean retiring;
    private boolean dropOrigin;
    private int visualPocket = -1;
    private int visualTicks;
    private long visualSample;
    private boolean visualBusy;

    public LuckyRouletteBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LUCKY_ROULETTE.get(), pos, state);
    }

    public void form(UUID identity) {
        machine = identity;
        setChanged();
    }

    public boolean isCore() {
        return getBlockState().getValue(LuckyRouletteBlock.PART) == 0;
    }

    public boolean busy() {
        return level != null && level.isClientSide ? visualBusy : round != null;
    }

    @Nullable
    public LuckyRouletteBlockEntity completeCore() {
        if (!(level instanceof ServerLevel server) || machine == null || retiring || isRemoved()) {
            return null;
        }
        BlockState state = getBlockState();
        BlockPos root = LuckyRouletteBlock.rootPosition(worldPosition, state);
        Direction facing = state.getValue(LuckyRouletteBlock.FACING);
        RouletteSavedData data = RouletteSavedData.get(server);
        LuckyRouletteBlockEntity core = null;
        for (int part = 0; part < LuckyRouletteBlock.PART_COUNT; part++) {
            BlockPos pos = LuckyRouletteBlock.partPosition(root, facing, part);
            LuckyRouletteBlockEntity member = find(server, pos, state.setValue(LuckyRouletteBlock.PART, part));
            if (member == null || data.removing(machine, pos) || (pos.equals(worldPosition) && member != this)) {
                return null;
            }
            if (part == 0) {
                core = member;
            }
        }
        return core;
    }

    @Nullable
    private LuckyRouletteBlockEntity find(ServerLevel server, BlockPos pos, BlockState expected) {
        LevelChunk chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null && chunk.getBlockState(pos) == expected
                && chunk.getBlockEntity(pos) instanceof LuckyRouletteBlockEntity member
                && machine.equals(member.machine) && !member.retiring && !member.isRemoved()) {
            return member;
        }
        return null;
    }

    public boolean canDismantle() {
        if (level == null || retiring || isRemoved()) {
            return false;
        }
        BlockState state = getBlockState();
        BlockPos root = LuckyRouletteBlock.rootPosition(worldPosition, state);
        if (level instanceof ServerLevel server) {
            if (machine == null) {
                return false;
            }
            LuckyRouletteBlockEntity core = isCore() ? this : find(server, root, state.setValue(LuckyRouletteBlock.PART, 0));
            RouletteSavedData data = RouletteSavedData.get(server);
            return core != null && !core.busy() && !data.removing(machine, root) && !data.removing(machine, worldPosition);
        }
        return level.hasChunkAt(root) && level.getBlockEntity(root) instanceof LuckyRouletteBlockEntity core && !core.busy();
    }

    public boolean mayDrop() {
        return dropOrigin || canDismantle();
    }

    public void dismantle(ServerLevel server, BlockState oldState) {
        if (machine == null || retiring) {
            return;
        }
        RouletteSavedData data = RouletteSavedData.get(server);
        boolean first = !data.removing(machine, worldPosition);
        dropOrigin = first && canDismantle();
        retiring = true;
        detach(server, data);
        data.completeRemoval(machine, worldPosition);
        if (!first) {
            return;
        }

        BlockPos root = LuckyRouletteBlock.rootPosition(worldPosition, oldState);
        Direction facing = oldState.getValue(LuckyRouletteBlock.FACING);
        for (int part = 0; part < LuckyRouletteBlock.PART_COUNT; part++) {
            BlockPos pos = LuckyRouletteBlock.partPosition(root, facing, part);
            if (!pos.equals(worldPosition)) {
                data.markRemoval(machine, pos);
            }
        }
        for (int part = 0; part < LuckyRouletteBlock.PART_COUNT; part++) {
            BlockPos pos = LuckyRouletteBlock.partPosition(root, facing, part);
            if (pos.equals(worldPosition)) {
                continue;
            }
            LuckyRouletteBlockEntity member = find(server, pos, oldState.setValue(LuckyRouletteBlock.PART, part));
            if (member != null) {
                member.removeMarked(server, data);
            } else if (server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null) {
                data.completeRemoval(machine, pos);
            }
        }
    }

    private void removeMarked(ServerLevel server, RouletteSavedData data) {
        retiring = true;
        detach(server, data);
        if (server.setBlock(worldPosition, getBlockState().getFluidState().createLegacyBlock(),
                Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS)) {
            data.completeRemoval(machine, worldPosition);
        } else {
            setChanged();
        }
    }

    private void detach(ServerLevel server, RouletteSavedData data) {
        if (round != null) {
            data.detach(round, server.getGameTime());
            round = null;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LuckyRouletteBlockEntity member) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        RouletteSavedData data = RouletteSavedData.get(server);
        if (member.machine == null) {
            server.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        } else if (member.retiring || data.removing(member.machine, pos)) {
            member.removeMarked(server, data);
        } else if (member.round != null && member.round.ticks() > 0) {
            member.advance(server);
        }
    }

    public boolean start(ServerPlayer player, RouletteRules.Bet bet) {
        if (!(level instanceof ServerLevel server) || !isCore() || round != null
                || !RouletteRules.debit(player.getInventory(), bet.currency(), bet.stake())) {
            return false;
        }
        round = RouletteRound.start(player.getUUID(), bet, server.getRandom().nextInt(RouletteRules.POCKETS));
        sync(server);
        server.playSound(null, worldPosition, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.45F, 1.4F);
        return true;
    }

    private void advance(ServerLevel server) {
        round = round.tick();
        if (round.ticks() == 0) {
            lastPocket = round.pocket();
            round = round.settle();
            boolean won = round.pending() > 0;
            ServerPlayer owner = server.getServer().getPlayerList().getPlayer(round.player());
            server.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.7F, 0.8F);
            if (owner != null) {
                owner.displayClientMessage(Component.translatable(won ? "roulette.waterworld.won" : "roulette.waterworld.lost",
                        lastPocket), true);
            }
            if (won) {
                server.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.75F, 1.0F);
                if (owner != null) {
                    claim(owner);
                }
            } else {
                round = null;
                if (owner != null) {
                    owner.playNotifySound(ModSounds.ROULETTE_FAILURE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                }
            }
            sync(server);
        } else if (round.ticks() % 20 == 0) {
            sync(server);
        } else {
            setChanged();
        }
    }

    public int pendingFor(UUID player) {
        return round != null && round.player().equals(player) ? round.pending() : 0;
    }

    public int pendingCurrencyFor(UUID player) {
        return pendingFor(player) > 0 ? round.bet().currencyIndex() : -1;
    }

    public boolean claim(ServerPlayer player) {
        if (!(level instanceof ServerLevel server) || pendingFor(player.getUUID()) == 0) {
            return false;
        }
        RouletteRound settled = round;
        int remaining = RouletteRules.deliver(player.getInventory(), settled.bet().currency(), settled.pending());
        if (remaining == settled.pending()) {
            return false;
        }
        round = remaining == 0 ? null : settled.withPending(remaining);
        sync(server);
        if (remaining == 0) {
            PlayerTitles.onRoulettePayoutCompleted(player, settled);
        }
        player.containerMenu.broadcastChanges();
        return true;
    }

    private void sync(ServerLevel server) {
        setChanged();
        BlockState state = getBlockState();
        server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (machine != null) {
            tag.putUUID("Machine", machine);
            if (retiring) {
                tag.putBoolean("Retiring", true);
            }
        }
        if (isCore()) {
            tag.putInt("LastPocket", lastPocket);
            if (round != null) {
                tag.put("Round", round.save());
            }
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.getBoolean("Visual")) {
            lastPocket = tag.getInt("LastPocket");
            visualPocket = tag.getInt("TargetPocket");
            visualTicks = tag.getInt("Remaining");
            visualSample = tag.getLong("Sample");
            visualBusy = tag.getBoolean("Busy");
        } else {
            machine = tag.hasUUID("Machine") ? tag.getUUID("Machine") : null;
            retiring = tag.getBoolean("Retiring");
            round = isCore() && machine != null ? RouletteRound.load(tag.getCompound("Round")) : null;
            lastPocket = tag.contains("LastPocket") ? tag.getInt("LastPocket") : -1;
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Visual", true);
        tag.putBoolean("Busy", round != null);
        tag.putInt("LastPocket", lastPocket);
        tag.putInt("TargetPocket", round != null && round.ticks() > 0 ? round.pocket() : -1);
        tag.putInt("Remaining", round == null ? 0 : round.ticks());
        tag.putLong("Sample", level == null ? 0 : level.getGameTime());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public int lastPocket() {
        return lastPocket;
    }

    public int animationPocket() {
        return visualPocket;
    }

    public float elapsed(float partialTick) {
        long sinceSample = level == null ? 0 : Math.max(0, level.getGameTime() - visualSample);
        return RouletteRules.SPIN_TICKS - visualTicks + sinceSample + partialTick;
    }

    @Override
    public AABB getRenderBoundingBox() {
        Direction facing = getBlockState().getValue(LuckyRouletteBlock.FACING);
        BlockPos opposite = LuckyRouletteBlock.partPosition(worldPosition, facing, 3);
        return new AABB(worldPosition).minmax(new AABB(opposite));
    }
}
