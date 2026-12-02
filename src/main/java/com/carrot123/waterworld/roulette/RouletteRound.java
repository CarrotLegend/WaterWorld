package com.carrot123.waterworld.roulette;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

public record RouletteRound(UUID id, UUID player, RouletteRules.Bet bet, int pocket, int ticks, int pending) {
    public static RouletteRound start(UUID player, RouletteRules.Bet bet, int pocket) {
        return new RouletteRound(UUID.randomUUID(), player, bet, pocket, RouletteRules.SPIN_TICKS, 0);
    }

    public RouletteRound tick() {
        return new RouletteRound(id, player, bet, pocket, ticks - 1, pending);
    }

    public RouletteRound settle() {
        int reward = RouletteRules.colorOf(pocket) == bet.color() ? bet.payout() : 0;
        return new RouletteRound(id, player, bet, pocket, 0, reward);
    }

    public RouletteRound withPending(int remaining) {
        return new RouletteRound(id, player, bet, pocket, 0, remaining);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putUUID("Player", player);
        tag.putInt("Bet", bet.action());
        tag.putInt("Pocket", pocket);
        tag.putInt("Ticks", ticks);
        tag.putInt("Pending", pending);
        return tag;
    }

    public static RouletteRound load(CompoundTag tag) {
        RouletteRules.Bet bet = RouletteRules.decode(tag.getInt("Bet"));
        int pocket = tag.getInt("Pocket");
        int ticks = tag.getInt("Ticks");
        int pending = tag.getInt("Pending");
        if (!tag.hasUUID("Id") || !tag.hasUUID("Player") || !tag.contains("Bet")
                || bet == null || pocket < 0 || pocket >= RouletteRules.POCKETS
                || ticks < 0 || ticks > RouletteRules.SPIN_TICKS || pending < 0 || pending > bet.payout()
                || (ticks > 0 && pending != 0) || (ticks == 0 && pending == 0)
                || (pending > 0 && RouletteRules.colorOf(pocket) != bet.color())) {
            return null;
        }
        return new RouletteRound(tag.getUUID("Id"), tag.getUUID("Player"), bet, pocket, ticks, pending);
    }
}
