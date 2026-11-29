package com.carrot123.waterworld.worldgen.structure;

import com.carrot123.waterworld.registry.ModWorldgen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

public final class CityGroupPlacement extends StructurePlacement {
    private static final MapCodec<CityGroupPlacement> SETTINGS = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("salt").forGetter(CityGroupPlacement::groupSalt),
            Codec.intRange(16, 64).optionalFieldOf("region_size_chunks", 32).forGetter(CityGroupPlacement::regionSize),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("group_frequency", 1.0F).forGetter(CityGroupPlacement::groupFrequency),
            Codec.intRange(1, 24).optionalFieldOf("group_min_count", 16).forGetter(CityGroupPlacement::minCount),
            Codec.intRange(1, 24).optionalFieldOf("group_max_count", 24).forGetter(CityGroupPlacement::maxCount),
            Codec.intRange(1, 24).optionalFieldOf("group_average_count", 20).forGetter(CityGroupPlacement::averageCount),
            Codec.intRange(5, 50).optionalFieldOf("min_building_gap", 5).forGetter(CityGroupPlacement::minGap),
            Codec.intRange(5, 50).optionalFieldOf("preferred_max_building_gap", 20).forGetter(CityGroupPlacement::preferredGap),
            Codec.intRange(5, 50).optionalFieldOf("max_building_gap", 50).forGetter(CityGroupPlacement::maxGap)
    ).apply(instance, CityGroupPlacement::new));

    public static final Codec<CityGroupPlacement> CODEC =
            SETTINGS.flatXmap(CityGroupPlacement::validate, CityGroupPlacement::validate).codec();

    private final int regionSize;
    private final float groupFrequency;
    private final int minCount;
    private final int maxCount;
    private final int averageCount;
    private final int minGap;
    private final int preferredGap;
    private final int maxGap;

    private CityGroupPlacement(int salt, int regionSize, float groupFrequency, int minCount, int maxCount,
                               int averageCount, int minGap, int preferredGap, int maxGap) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, salt, Optional.empty());
        this.regionSize = regionSize;
        this.groupFrequency = groupFrequency;
        this.minCount = minCount;
        this.maxCount = maxCount;
        this.averageCount = averageCount;
        this.minGap = minGap;
        this.preferredGap = preferredGap;
        this.maxGap = maxGap;
    }

    private static DataResult<CityGroupPlacement> validate(CityGroupPlacement placement) {
        if (placement.minCount > placement.maxCount
                || placement.minCount + placement.maxCount != 2 * placement.averageCount) {
            return DataResult.error(() -> "Group count bounds must be ordered and centered on group_average_count");
        }
        if (placement.minGap > placement.preferredGap || placement.preferredGap > placement.maxGap) {
            return DataResult.error(() -> "Building gap limits must be in ascending order");
        }
        return DataResult.success(placement);
    }

    int groupSalt() {
        return salt();
    }

    int regionSize() {
        return regionSize;
    }

    float groupFrequency() {
        return groupFrequency;
    }

    int minCount() {
        return minCount;
    }

    int maxCount() {
        return maxCount;
    }

    int averageCount() {
        return averageCount;
    }

    int minGap() {
        return minGap;
    }

    int preferredGap() {
        return preferredGap;
    }

    int maxGap() {
        return maxGap;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return false;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.CITY_GROUP_PLACEMENT.get();
    }
}
