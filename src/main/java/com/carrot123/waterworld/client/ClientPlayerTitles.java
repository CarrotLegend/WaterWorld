package com.carrot123.waterworld.client;

import com.carrot123.waterworld.network.PlayerTitleNetwork;
import com.carrot123.waterworld.title.PlayerTitles;
import com.carrot123.waterworld.title.PlayerTitles.Title;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientPlayerTitles {
    private static final Map<UUID, EnumSet<Title>> TITLES = new HashMap<>();

    private ClientPlayerTitles() {
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        PlayerTitleNetwork.setClientHandler(ClientPlayerTitles::receive);
    }

    private static void receive(PlayerTitleNetwork.Unlocked packet) {
        if (!TITLES.computeIfAbsent(packet.player(), id -> EnumSet.noneOf(Title.class)).add(packet.title())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            Player player = minecraft.level.getPlayerByUUID(packet.player());
            if (player != null) {
                player.refreshDisplayName();
            }
        }
    }

    @Mod.EventBusSubscriber(modid = "waterworld", value = Dist.CLIENT)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void formatName(PlayerEvent.NameFormat event) {
            if (!event.getEntity().level().isClientSide) {
                return;
            }
            EnumSet<Title> titles = TITLES.get(event.getEntity().getUUID());
            if (titles == null) {
                return;
            }
            Component current = event.getDisplayname();
            Component name = current == null ? event.getUsername() : current;
            for (Title title : titles) {
                name = PlayerTitles.prepend(name, title);
            }
            event.setDisplayname(name);
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            TITLES.clear();
        }
    }
}
