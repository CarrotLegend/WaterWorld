package com.carrot123.waterworld.mixin;

import com.carrot123.waterworld.worldgen.OceanFlood;
import com.carrot123.waterworld.worldgen.OceanWorld;
import com.carrot123.waterworld.worldgen.structure.CityGroupPlanner;
import com.carrot123.waterworld.worldgen.structure.RandomNbtStructure;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;

@Mixin(ChunkStatus.class)
public class ChunkStatusMixin {
    @Redirect(method = "lambda$static$2(Lnet/minecraft/world/level/chunk/ChunkStatus;Ljava/util/concurrent/Executor;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/server/level/ThreadedLevelLightEngine;Ljava/util/function/Function;Ljava/util/List;Lnet/minecraft/world/level/chunk/ChunkAccess;)Ljava/util/concurrent/CompletableFuture;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createStructures(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;)V"),
            require = 1, allow = 1)
    private static void waterworld$createAllowedStructures(ChunkGenerator generator, RegistryAccess registry,
                                                            ChunkGeneratorStructureState state, StructureManager manager,
                                                            ChunkAccess chunk, StructureTemplateManager templates,
                                                            ChunkStatus status, Executor executor, ServerLevel level) {
        if (!CityGroupPlanner.isWaterworldSave(level)) {
            generator.createStructures(registry, state, manager, chunk, templates);
        } else if (level.dimension().equals(Level.OVERWORLD) && !chunk.getStatus().isOrAfter(ChunkStatus.STRUCTURE_STARTS)) {
            CityGroupPlanner.createStart(level, generator, manager, chunk, templates);
        }
    }

    @Inject(method = "generate", at = @At("HEAD"))
    private void waterworld$flood(Executor executor, ServerLevel level, ChunkGenerator generator,
                                 StructureTemplateManager structures, ThreadedLevelLightEngine light,
                                 Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> full,
                                 List<ChunkAccess> chunks,
                                 CallbackInfoReturnable<CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> cir) {
        ChunkStatus target = (ChunkStatus) (Object) this;
        if ((target != ChunkStatus.FEATURES && target != ChunkStatus.LIGHT)
                || !level.dimension().equals(Level.OVERWORLD) || !OceanWorld.isOcean(generator)) {
            return;
        }
        ChunkAccess chunk = chunks.get(chunks.size() / 2);
        if (chunk.getStatus().isOrAfter(target)) {
            return;
        }
        boolean cityChunk = chunk.getAllReferences().entrySet().stream().anyMatch(entry ->
                entry.getKey() instanceof RandomNbtStructure structure && structure.usesWaterworldOcean()
                        && !entry.getValue().isEmpty());
        if (cityChunk == (target == ChunkStatus.FEATURES)) {
            OceanFlood.finish(chunk, OceanWorld.sea(generator), OceanWorld.isLayered(generator));
        }
    }
}
