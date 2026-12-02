package com.carrot123.waterworld.roulette;

import com.carrot123.waterworld.title.PlayerTitles;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waterworld")
public final class RouletteSavedData extends SavedData {
    private final Map<UUID, Set<Long>> removals = new HashMap<>();
    private final Map<UUID, DetachedRound> detached = new HashMap<>();

    public static RouletteSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(RouletteSavedData::load, RouletteSavedData::new,
                "waterworld_lucky_roulette");
    }

    public boolean removing(UUID machine, BlockPos pos) {
        Set<Long> positions = removals.get(machine);
        return positions != null && positions.contains(pos.asLong());
    }

    public void markRemoval(UUID machine, BlockPos pos) {
        if (removals.computeIfAbsent(machine, key -> new HashSet<>()).add(pos.asLong())) {
            setDirty();
        }
    }

    public void completeRemoval(UUID machine, BlockPos pos) {
        Set<Long> positions = removals.get(machine);
        if (positions != null && positions.remove(pos.asLong())) {
            if (positions.isEmpty()) {
                removals.remove(machine);
            }
            setDirty();
        }
    }

    public void detach(RouletteRound round, long gameTime) {
        RouletteRound reward = round.ticks() > 0 ? round.settle() : round;
        if (reward.pending() > 0 && detached.putIfAbsent(round.id(),
                new DetachedRound(reward, gameTime + round.ticks())) == null) {
            setDirty();
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel server
                && server.getGameTime() % 20 == 0) {
            get(server).retryDeliveries(server);
        }
    }

    private void retryDeliveries(ServerLevel level) {
        var iterator = detached.values().iterator();
        while (iterator.hasNext()) {
            DetachedRound entry = iterator.next();
            RouletteRound round = entry.round;
            if (entry.readyAt > level.getGameTime()) {
                continue;
            }
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(round.player());
            if (owner == null) {
                continue;
            }
            int remaining = RouletteRules.deliver(owner.getInventory(), round.bet().currency(), round.pending());
            if (remaining == round.pending()) {
                continue;
            }
            setDirty();
            if (remaining == 0) {
                iterator.remove();
                PlayerTitles.onRoulettePayoutCompleted(owner, round);
            } else {
                entry.round = round.withPending(remaining);
            }
            owner.containerMenu.broadcastChanges();
        }
    }

    private static RouletteSavedData load(CompoundTag tag) {
        RouletteSavedData data = new RouletteSavedData();
        for (Tag raw : tag.getList("Removals", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            if (entry.hasUUID("Machine")) {
                Set<Long> positions = new HashSet<>();
                for (long pos : entry.getLongArray("Positions")) {
                    positions.add(pos);
                }
                if (!positions.isEmpty()) {
                    data.removals.put(entry.getUUID("Machine"), positions);
                }
            }
        }
        for (Tag raw : tag.getList("Detached", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            RouletteRound round = RouletteRound.load(entry.getCompound("Round"));
            if (round != null && round.pending() > 0) {
                data.detached.put(round.id(), new DetachedRound(round, entry.getLong("ReadyAt")));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag removalsTag = new ListTag();
        removals.forEach((machine, positions) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Machine", machine);
            entry.putLongArray("Positions", positions.stream().mapToLong(Long::longValue).toArray());
            removalsTag.add(entry);
        });
        tag.put("Removals", removalsTag);
        ListTag detachedTag = new ListTag();
        detached.values().forEach(value -> {
            CompoundTag entry = new CompoundTag();
            entry.put("Round", value.round.save());
            entry.putLong("ReadyAt", value.readyAt);
            detachedTag.add(entry);
        });
        tag.put("Detached", detachedTag);
        return tag;
    }

    private static final class DetachedRound {
        private RouletteRound round;
        private final long readyAt;

        private DetachedRound(RouletteRound round, long readyAt) {
            this.round = round;
            this.readyAt = readyAt;
        }
    }
}
