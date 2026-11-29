package com.carrot123.waterworld.registry;

import com.carrot123.waterworld.worldgen.LayeredOceanBiomeSource;
import com.carrot123.waterworld.worldgen.OceanRegionDensity;
import com.carrot123.waterworld.worldgen.structure.CityGroupPlacement;
import com.carrot123.waterworld.worldgen.structure.RandomNbtStructure;
import com.carrot123.waterworld.worldgen.structure.RandomNbtStructurePiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModWorldgen {
    private static final ResourceLocation CITY_GROUP_ID = ResourceLocation.fromNamespaceAndPath("waterworld", "city_group");
    public static final RegistryObject<StructurePlacementType<CityGroupPlacement>> CITY_GROUP_PLACEMENT =
            RegistryObject.create(CITY_GROUP_ID, Registries.STRUCTURE_PLACEMENT, "waterworld");
    private static final ResourceLocation RANDOM_NBT_ID = ResourceLocation.fromNamespaceAndPath("waterworld", "random_nbt_structure");
    public static final RegistryObject<StructureType<RandomNbtStructure>> RANDOM_NBT_STRUCTURE =
            RegistryObject.create(RANDOM_NBT_ID, Registries.STRUCTURE_TYPE, "waterworld");
    public static final RegistryObject<StructurePieceType> RANDOM_NBT_PIECE =
            RegistryObject.create(RANDOM_NBT_ID, Registries.STRUCTURE_PIECE, "waterworld");

    private ModWorldgen() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.STRUCTURE_PLACEMENT, CITY_GROUP_ID, () -> CITY_GROUP_CODEC_TYPE);
        event.register(Registries.STRUCTURE_TYPE, RANDOM_NBT_ID, () -> RANDOM_NBT_CODEC_TYPE);
        event.register(Registries.STRUCTURE_PIECE, RANDOM_NBT_ID, () -> (StructurePieceType) RandomNbtStructurePiece::new);
        event.register(Registries.BIOME_SOURCE, ResourceLocation.fromNamespaceAndPath("waterworld", "layered_ocean"),
                () -> LayeredOceanBiomeSource.CODEC);
        event.register(Registries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath("waterworld", "ocean_region"),
                () -> OceanRegionDensity.CODEC.codec());
    }

    private static final StructureType<RandomNbtStructure> RANDOM_NBT_CODEC_TYPE = () -> RandomNbtStructure.CODEC;
    private static final StructurePlacementType<CityGroupPlacement> CITY_GROUP_CODEC_TYPE = () -> CityGroupPlacement.CODEC;
}
