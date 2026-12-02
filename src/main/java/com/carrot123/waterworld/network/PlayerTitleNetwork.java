package com.carrot123.waterworld.network;

import com.carrot123.waterworld.title.PlayerTitles.Title;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PlayerTitleNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath("waterworld", "player_titles"), () -> PROTOCOL,
            PROTOCOL::equals, PROTOCOL::equals);
    private static Consumer<Unlocked> clientHandler = packet -> {};

    private PlayerTitleNetwork() {
    }

    @SubscribeEvent
    public static void register(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CHANNEL.messageBuilder(Unlocked.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Unlocked::write)
                .decoder(Unlocked::read)
                .consumerMainThread((packet, context) -> clientHandler.accept(packet))
                .add());
    }

    public static void setClientHandler(Consumer<Unlocked> handler) {
        clientHandler = handler;
    }

    public static void send(ServerPlayer observer, ServerPlayer subject, Title title) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> observer), new Unlocked(subject.getUUID(), title));
    }

    public static void broadcast(ServerPlayer subject, Title title) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> subject), new Unlocked(subject.getUUID(), title));
    }

    public record Unlocked(UUID player, Title title) {
        private void write(FriendlyByteBuf buffer) {
            buffer.writeUUID(player);
            buffer.writeEnum(title);
        }

        private static Unlocked read(FriendlyByteBuf buffer) {
            return new Unlocked(buffer.readUUID(), buffer.readEnum(Title.class));
        }
    }
}
