package com.carrot123.waterworld.title;

import com.carrot123.waterworld.network.PlayerTitleNetwork;
import com.carrot123.waterworld.roulette.RouletteRound;
import com.carrot123.waterworld.roulette.RouletteRules;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waterworld")
public final class PlayerTitles {
    private static final String TITLES_TAG = "WaterWorldTitles";

    private PlayerTitles() {
    }

    public enum Title {
        WOLF_OF_WALL_STREET("wolf_of_wall_street");

        private final String id;

        Title(String id) {
            this.id = id;
        }

        private String translationKey() {
            return "title.waterworld." + id;
        }
    }

    public static void onRoulettePayoutCompleted(ServerPlayer player, RouletteRound round) {
        if (round.pending() <= 0 || round.ticks() != 0 || !round.player().equals(player.getUUID())
                || round.bet().color() != RouletteRules.Color.GREEN
                || RouletteRules.colorOf(round.pocket()) != RouletteRules.Color.GREEN) {
            return;
        }

        Title title = Title.WOLF_OF_WALL_STREET;
        if (hasTitle(player, title)) {
            return;
        }
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag titles = persisted.getCompound(TITLES_TAG);
        titles.putBoolean(title.id, true);
        persisted.put(TITLES_TAG, titles);
        root.put(Player.PERSISTED_NBT_TAG, persisted);

        player.refreshDisplayName();
        player.refreshTabListName();
        PlayerTitleNetwork.broadcast(player, title);
        player.sendSystemMessage(Component.translatable("title.waterworld.unlocked", badge(title)).withStyle(ChatFormatting.GOLD));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1.0F, 1.0F);
    }

    private static boolean hasTitle(ServerPlayer player, Title title) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(TITLES_TAG).getBoolean(title.id);
    }

    private static Component format(ServerPlayer player, Component name) {
        for (Title title : Title.values()) {
            if (hasTitle(player, title)) {
                name = prepend(name, title);
            }
        }
        return name;
    }

    public static Component prepend(Component name, Title title) {
        if (containsTitle(name, title.translationKey())) {
            return name;
        }
        return Component.empty().append(badge(title)).append(" ").append(name.copy());
    }

    private static Component badge(Title title) {
        return Component.literal("[").append(Component.translatable(title.translationKey())).append("]")
                .withStyle(ChatFormatting.GOLD);
    }

    private static boolean containsTitle(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents contents) {
            if (contents.getKey().equals(key)) {
                return true;
            }
            for (Object argument : contents.getArgs()) {
                if (argument instanceof Component nested && containsTitle(nested, key)) {
                    return true;
                }
            }
        }
        for (Component sibling : component.getSiblings()) {
            if (containsTitle(sibling, key)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void formatName(PlayerEvent.NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Component name = event.getDisplayname();
            event.setDisplayname(format(player, name == null ? event.getUsername() : name));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void formatTabName(PlayerEvent.TabListNameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Component name = event.getDisplayName();
            for (Title title : Title.values()) {
                if (hasTitle(player, title)) {
                    name = prepend(name == null ? player.getDisplayName() : name, title);
                }
            }
            event.setDisplayName(name);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer subject) {
            synchronize(observer, subject);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        refresh(event);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        refresh(event);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        refresh(event);
    }

    private static void refresh(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && hasAnyTitle(player)) {
            player.refreshDisplayName();
            player.refreshTabListName();
            synchronize(player, player);
        }
    }

    private static boolean hasAnyTitle(ServerPlayer player) {
        for (Title title : Title.values()) {
            if (hasTitle(player, title)) {
                return true;
            }
        }
        return false;
    }

    private static void synchronize(ServerPlayer observer, ServerPlayer subject) {
        for (Title title : Title.values()) {
            if (hasTitle(subject, title)) {
                PlayerTitleNetwork.send(observer, subject, title);
            }
        }
    }

    @SubscribeEvent
    public static void refreshTabTeamName(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player
                && player.tickCount % 20 == 0 && hasAnyTitle(player)) {
            player.refreshTabListName();
        }
    }
}
