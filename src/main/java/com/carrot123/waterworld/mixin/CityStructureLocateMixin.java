package com.carrot123.waterworld.mixin;

import com.carrot123.waterworld.worldgen.OceanWorld;
import com.carrot123.waterworld.worldgen.structure.CityGroupPlanner;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkGenerator.class)
public class CityStructureLocateMixin {
    @Inject(method = "findNearestMapStructure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/HolderSet;Lnet/minecraft/core/BlockPos;IZ)Lcom/mojang/datafixers/util/Pair;",
            at = @At("RETURN"), cancellable = true, require = 1)
    private void waterworld$locatePlannedCity(ServerLevel level, HolderSet<Structure> requested, BlockPos origin,
                                            int radius, boolean skipKnown,
                                            CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> cir) {
        Pair<BlockPos, Holder<Structure>> vanilla = cir.getReturnValue();
        if (!OceanWorld.isOcean(level) || !level.getServer().getWorldData().worldGenOptions().generateStructures()
                || (skipKnown && vanilla != null) || requested.stream().noneMatch(CityGroupPlanner::isCity)) {
            return;
        }
        Pair<BlockPos, Holder<Structure>> city = CityGroupPlanner.locate(level, (ChunkGenerator) (Object) this,
                requested, origin, radius, skipKnown);
        if (city != null && (vanilla == null || CityGroupPlanner.distanceSquared(origin, city.getFirst())
                < CityGroupPlanner.distanceSquared(origin, vanilla.getFirst()))) {
            cir.setReturnValue(city);
        }
    }
}
