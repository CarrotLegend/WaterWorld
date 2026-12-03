package com.carrot123.waterworld.client;

import com.carrot123.waterworld.fishing.FishWeights;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waterworld", value = Dist.CLIENT)
public final class FishWeightTooltip {
    private FishWeightTooltip() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        int weight = FishWeights.getWeight(event.getItemStack());
        if (weight == 0) {
            return;
        }
        List<Component> lines = event.getToolTip();
        lines.removeIf(line -> line.getContents() instanceof TranslatableContents text
                && "aquaculture.fishWeight.weight".equals(text.getKey()));
        lines.add(Math.min(1, lines.size()), Component.translatable("tooltip.waterworld.fish_weight", FishWeights.format(weight))
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
