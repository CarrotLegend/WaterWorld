package com.carrot123.waterworld.worldgen.structure;

import com.carrot123.waterworld.registry.ModWorldgen;
import com.carrot123.waterworld.worldgen.OceanWorld;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;

public final class RandomNbtStructure extends Structure {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int STRUCTURE_REFERENCE_RADIUS = 8;
    private static final ResourceLocation EMPTY_PROCESSORS = ResourceLocation.withDefaultNamespace("empty");
    private static final Codec<List<WeightedTemplate>> TEMPLATES_CODEC = WeightedTemplate.CODEC.listOf()
            .comapFlatMap(templates -> {
                long total = templates.stream().mapToLong(WeightedTemplate::weight).sum();
                if (templates.isEmpty() || total > Integer.MAX_VALUE) {
                    return DataResult.error(() -> "templates must be nonempty and have total weight at most " + Integer.MAX_VALUE);
                }
                return DataResult.success(List.copyOf(templates));
            }, templates -> templates);

    public static final Codec<RandomNbtStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            TEMPLATES_CODEC.fieldOf("templates").forGetter(structure -> structure.templates),
            Heightmap.Types.CODEC.optionalFieldOf("heightmap", Heightmap.Types.OCEAN_FLOOR_WG).forGetter(structure -> structure.heightmap),
            Codec.INT.optionalFieldOf("height_offset", 0).forGetter(structure -> structure.heightOffset),
            Rotation.CODEC.optionalFieldOf("rotation", Rotation.NONE).forGetter(structure -> structure.rotation),
            ResourceLocation.CODEC.optionalFieldOf("processors", EMPTY_PROCESSORS).forGetter(structure -> structure.processors),
            Codec.BOOL.optionalFieldOf("waterworld_ocean_only", false).forGetter(structure -> structure.oceanOnly),
            Codec.BOOL.optionalFieldOf("require_full_biome", false).forGetter(structure -> structure.requireFullBiome),
            Codec.BOOL.optionalFieldOf("underwater", false).forGetter(structure -> structure.underwater),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("max_floor_variation").forGetter(structure -> structure.maxFloorVariation)
    ).apply(instance, RandomNbtStructure::new));

    private final List<WeightedTemplate> templates;
    private final int totalWeight;
    private final Heightmap.Types heightmap;
    private final int heightOffset;
    private final Rotation rotation;
    private final ResourceLocation processors;
    private final boolean oceanOnly;
    private final boolean requireFullBiome;
    private final boolean underwater;
    private final Optional<Integer> maxFloorVariation;

    private RandomNbtStructure(StructureSettings settings, List<WeightedTemplate> templates, Heightmap.Types heightmap,
                               int heightOffset, Rotation rotation, ResourceLocation processors, boolean oceanOnly,
                               boolean requireFullBiome, boolean underwater, Optional<Integer> maxFloorVariation) {
        super(settings);
        this.templates = templates;
        this.totalWeight = templates.stream().mapToInt(WeightedTemplate::weight).sum();
        this.heightmap = heightmap;
        this.heightOffset = heightOffset;
        this.rotation = rotation;
        this.processors = processors;
        this.oceanOnly = oceanOnly;
        this.requireFullBiome = requireFullBiome;
        this.underwater = underwater;
        this.maxFloorVariation = maxFloorVariation;
    }

    public boolean usesWaterworldOcean() {
        return oceanOnly;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (oceanOnly && !OceanWorld.isOcean(context.chunkGenerator())) {
            return Optional.empty();
        }

        ResourceLocation id = selectTemplate(context.random());
        return templateBounds(context, id)
                .flatMap(bounds -> planTemplate(context, id, bounds, context.chunkPos()))
                .flatMap(plan -> createPiece(context, plan)
                        .map(piece -> new GenerationStub(plan.center(), builder -> builder.addPiece(piece))));
    }

    Optional<BoundingBox> templateBounds(GenerationContext context, ResourceLocation id) {
        ResourceLocation structureId = context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(this);
        StructureTemplate template;
        try {
            template = context.structureTemplateManager().get(id).orElse(null);
        } catch (RuntimeException exception) {
            LOGGER.error("Could not read template {} for structure {}", id, structureId, exception);
            return Optional.empty();
        }
        if (template == null || template.getSize().getX() <= 0 || template.getSize().getY() <= 0
                || template.getSize().getZ() <= 0) {
            LOGGER.error("Missing or empty template {} for structure {}", id, structureId);
            return Optional.empty();
        }

        return Optional.of(template.getBoundingBox(new StructurePlaceSettings().setRotation(rotation), BlockPos.ZERO));
    }

    Optional<PlannedTemplate> planTemplate(GenerationContext context, ResourceLocation id, BoundingBox relative, ChunkPos chunk) {
        int centerX = chunk.getMiddleBlockX();
        int centerZ = chunk.getMiddleBlockZ();
        BoundingBox footprint = footprint(relative, chunk);
        int minX = footprint.minX();
        int maxX = footprint.maxX();
        int minZ = footprint.minZ();
        int maxZ = footprint.maxZ();

        if (!withinReferenceRadius(chunk, minX, maxX, minZ, maxZ)) {
            ResourceLocation structureId = context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(this);
            LOGGER.error("Template {} for structure {} extends beyond the structure reference radius", id, structureId);
            return Optional.empty();
        }

        int[] heights = sampleFloor(context, minX, centerX, maxX, minZ, centerZ, maxZ);
        Arrays.sort(heights);
        if (maxFloorVariation.isPresent() && heights[8] - heights[0] > maxFloorVariation.get()) {
            return Optional.empty();
        }
        long floor = (long) heights[4] + heightOffset;
        long top = floor + relative.getYSpan() - 1;
        if (floor <= context.heightAccessor().getMinBuildHeight() || top >= context.heightAccessor().getMaxBuildHeight()
                || (underwater && top >= context.chunkGenerator().getSeaLevel())) {
            return Optional.empty();
        }
        int y = (int) floor;
        if (requireFullBiome && !fitsBiome(context, minX, maxX, y, minZ, maxZ)) {
            return Optional.empty();
        }

        BlockPos origin = new BlockPos(minX - relative.minX(), y - relative.minY(), minZ - relative.minZ());
        return Optional.of(new PlannedTemplate(id, origin, new BlockPos(centerX, y, centerZ),
                new BoundingBox(minX, y, minZ, maxX, (int) top, maxZ)));
    }

    static BoundingBox footprint(BoundingBox relative, ChunkPos chunk) {
        int width = relative.getXSpan();
        int depth = relative.getZSpan();
        int minX = chunk.getMiddleBlockX() - (width - 1) / 2;
        int minZ = chunk.getMiddleBlockZ() - (depth - 1) / 2;
        return new BoundingBox(minX, 0, minZ, minX + width - 1, 0, minZ + depth - 1);
    }

    boolean acceptsStartBiome(GenerationContext context, BlockPos center) {
        return biomes().contains(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX()),
                QuartPos.fromBlock(center.getY()), QuartPos.fromBlock(center.getZ()), context.randomState().sampler()));
    }

    Optional<RandomNbtStructurePiece> createPiece(GenerationContext context, PlannedTemplate plan) {
        StructureProcessorList processorList = context.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST).get(processors);
        if (processorList == null) {
            LOGGER.error("Missing processor list {} for structure {} (template {})", processors,
                    context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(this), plan.template());
            return Optional.empty();
        }
        if (context.structureTemplateManager().get(plan.template()).isEmpty()) {
            LOGGER.error("Missing planned template {} for structure {}", plan.template(),
                    context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(this));
            return Optional.empty();
        }
        return Optional.of(new RandomNbtStructurePiece(context.structureTemplateManager(),
                plan.template(), plan.origin(), rotation, processors, processorList));
    }

    ResourceLocation selectTemplate(RandomSource random) {
        int choice = random.nextInt(totalWeight);
        for (WeightedTemplate entry : templates) {
            choice -= entry.weight();
            if (choice < 0) {
                return entry.template();
            }
        }
        throw new IllegalStateException("Template weights do not match their total");
    }

    private int[] sampleFloor(GenerationContext context, int minX, int centerX, int maxX,
                              int minZ, int centerZ, int maxZ) {
        int[] heights = new int[9];
        int index = 0;
        for (int x : new int[]{minX, centerX, maxX}) {
            for (int z : new int[]{minZ, centerZ, maxZ}) {
                heights[index++] = context.chunkGenerator().getBaseHeight(
                        x, z, heightmap, context.heightAccessor(), context.randomState());
            }
        }
        return heights;
    }

    private boolean fitsBiome(GenerationContext context, int minX, int maxX, int y, int minZ, int maxZ) {
        int quartY = QuartPos.fromBlock(y);
        for (int x = QuartPos.fromBlock(minX); x <= QuartPos.fromBlock(maxX); x++) {
            for (int z = QuartPos.fromBlock(minZ); z <= QuartPos.fromBlock(maxZ); z++) {
                if (!biomes().contains(context.biomeSource().getNoiseBiome(x, quartY, z, context.randomState().sampler()))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean withinReferenceRadius(ChunkPos center, int minX, int maxX, int minZ, int maxZ) {
        return SectionPos.blockToSectionCoord(minX) >= center.x - STRUCTURE_REFERENCE_RADIUS
                && SectionPos.blockToSectionCoord(maxX) <= center.x + STRUCTURE_REFERENCE_RADIUS
                && SectionPos.blockToSectionCoord(minZ) >= center.z - STRUCTURE_REFERENCE_RADIUS
                && SectionPos.blockToSectionCoord(maxZ) <= center.z + STRUCTURE_REFERENCE_RADIUS;
    }

    @Override
    public StructureType<?> type() {
        return ModWorldgen.RANDOM_NBT_STRUCTURE.get();
    }

    record PlannedTemplate(ResourceLocation template, BlockPos origin, BlockPos center, BoundingBox bounds) {
    }

    private record WeightedTemplate(ResourceLocation template, int weight) {
        private static final Codec<WeightedTemplate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("template").forGetter(WeightedTemplate::template),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("weight", 1).forGetter(WeightedTemplate::weight)
        ).apply(instance, WeightedTemplate::new));
    }
}
