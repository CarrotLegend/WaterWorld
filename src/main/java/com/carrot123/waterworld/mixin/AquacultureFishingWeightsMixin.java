package com.carrot123.waterworld.mixin;

import com.carrot123.waterworld.fishing.FishWeights;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity", remap = false)
public abstract class AquacultureFishingWeightsMixin {
    @Unique private boolean waterworld$canceledCatch;

    @Redirect(method = {"retrieve(Lnet/minecraft/world/item/ItemStack;)I",
            "m_37156_(Lnet/minecraft/world/item/ItemStack;)I"},
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/eventbus/api/IEventBus;post(Lnet/minecraftforge/eventbus/api/Event;)Z"),
            remap = false, require = 2, allow = 2)
    private boolean waterworld$rememberCancellation(IEventBus bus, Event event) {
        boolean canceled = bus.post(event);
        if (event instanceof ItemFishedEvent) {
            waterworld$canceledCatch = canceled;
        }
        return canceled;
    }

    @Inject(method = "spawnLoot(Lnet/minecraft/world/entity/player/Player;Ljava/util/List;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private void waterworld$weighAquacultureCatch(Player player, List<ItemStack> drops, CallbackInfo ci) {
        if (waterworld$canceledCatch) {
            waterworld$canceledCatch = false;
            ci.cancel();
        } else if (player.level() instanceof ServerLevel level) {
            FishWeights.weighCatch(drops, level.getRandom());
        }
    }
}
