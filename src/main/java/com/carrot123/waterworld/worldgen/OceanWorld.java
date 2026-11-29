package com.carrot123.waterworld.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;

public class OceanWorld {
    public static final int LEGACY_SEA = 128;
    public static final int SEA = 800;
    public static final int SHALLOW_GROUND = 500;
    public static final int DEEP_GROUND = 100;
    private static final ResourceLocation LAYERED_ID = ResourceLocation.fromNamespaceAndPath("waterworld", "layered_ocean");
    private static final ResourceKey<DimensionType> LAYERED_DIMENSION_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, LAYERED_ID);
    public static final ResourceKey<WorldPreset> PRESET = ResourceKey.create(Registries.WORLD_PRESET, LAYERED_ID);
    public static final ResourceKey<NoiseGeneratorSettings> NOISE = ResourceKey.create(Registries.NOISE_SETTINGS,
            ResourceLocation.fromNamespaceAndPath("waterworld", "ocean_world"));
    public static final ResourceKey<NoiseGeneratorSettings> LAYERED_NOISE = ResourceKey.create(Registries.NOISE_SETTINGS, LAYERED_ID);

    public static boolean isOcean(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise
                && (noise.generatorSettings().is(NOISE) || noise.generatorSettings().is(LAYERED_NOISE));
    }

    public static boolean isOcean(Level level) {
        return level instanceof ServerLevel server && level.dimension().equals(Level.OVERWORLD)
                && isOcean(server.getChunkSource().getGenerator());
    }

    public static boolean isLayered(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().is(LAYERED_NOISE);
    }

    public static boolean isLayered(Level level) {
        return level instanceof ServerLevel server && level.dimension().equals(Level.OVERWORLD)
                && isLayered(server.getChunkSource().getGenerator());
    }

    public static Biome.Precipitation precipitationAt(Level level, Biome biome, BlockPos pos) {
        Biome.Precipitation precipitation = biome.getPrecipitationAt(pos);
        if (precipitation != Biome.Precipitation.SNOW) {
            return precipitation;
        }
        boolean layered = level.isClientSide
                ? level.dimension().equals(Level.OVERWORLD) && level.dimensionTypeId().equals(LAYERED_DIMENSION_TYPE)
                : isLayered(level);
        return layered ? Biome.Precipitation.RAIN : precipitation;
    }

    public static int sea(ChunkGenerator generator) {
        return isLayered(generator) ? SEA : LEGACY_SEA;
    }

    public static int sea(ServerLevel level) {
        return sea(level.getChunkSource().getGenerator());
    }

    public static WorldDimensions forceOverworld(RegistryAccess access, WorldDimensions dimensions) {
        WorldDimensions ocean = access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(PRESET).value().createWorldDimensions();
        LevelStem stem = ocean.dimensions().get(LevelStem.OVERWORLD);
        return new WorldDimensions(WorldDimensions.withOverworld(dimensions.dimensions(), stem.type(), stem.generator()));
    }
}
