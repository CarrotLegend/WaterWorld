package com.carrot123.waterworld.compat;

import dev.ghen.thirst.foundation.common.capability.ModCapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

public final class ThirstAccess {
    private static final int MAX_THIRST = 20;
    private static final String SUPPORTED_VERSION = "1.20.1-1.4.0";

    private ThirstAccess() {
    }

    public static boolean isSupported() {
        return ModList.get().getModContainerById("thirst")
                .filter(mod -> mod.getModInfo().getVersion().toString().equals(SUPPORTED_VERSION)).isPresent();
    }

    public static boolean canDrink(ServerPlayer player) {
        return isSupported() && Integration.hasThirst(player);
    }

    public static boolean drink(ServerPlayer player, int amount) {
        return isSupported() && Integration.drink(player, amount);
    }

    private static final class Integration {
        private static boolean hasThirst(ServerPlayer player) {
            return player.getCapability(ModCapabilities.PLAYER_THIRST).isPresent();
        }

        private static boolean drink(ServerPlayer player, int amount) {
            return player.getCapability(ModCapabilities.PLAYER_THIRST).map(thirst -> {
                int restored = Math.min(amount, Math.max(0, MAX_THIRST - thirst.getThirst()));
                thirst.drink(player, restored, 0);
                thirst.updateThirstData(player);
                return true;
            }).orElse(false);
        }
    }
}
