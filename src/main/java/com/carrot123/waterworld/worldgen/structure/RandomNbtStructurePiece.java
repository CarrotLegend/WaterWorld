package com.carrot123.waterworld.worldgen.structure;

import com.carrot123.waterworld.registry.ModWorldgen;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class RandomNbtStructurePiece extends TemplateStructurePiece {
    private static final BlockIgnoreProcessor CHUNK_CLIP = new ChunkClipProcessor();
    private final ResourceLocation processors;

    RandomNbtStructurePiece(StructureTemplateManager manager, ResourceLocation templateId, BlockPos origin,
                            Rotation rotation, ResourceLocation processors, StructureProcessorList processorList) {
        super(ModWorldgen.RANDOM_NBT_PIECE.get(), 0, manager, templateId, templateId.toString(),
                settings(rotation, processorList), origin);
        this.processors = processors;
    }

    public RandomNbtStructurePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModWorldgen.RANDOM_NBT_PIECE.get(), tag, requireSavedTemplate(context, tag),
                id -> settings(Rotation.valueOf(tag.getString("Rotation")), loadProcessors(context, tag)));
        this.processors = processorId(tag);
    }

    private static StructureTemplateManager requireSavedTemplate(StructurePieceSerializationContext context, CompoundTag tag) {
        ResourceLocation id = new ResourceLocation(tag.getString("Template"));
        StructureTemplateManager manager = context.structureTemplateManager();
        if (manager.get(id).isEmpty()) {
            throw new IllegalStateException("Missing saved structure template " + id);
        }
        return manager;
    }

    private static ResourceLocation processorId(CompoundTag tag) {
        return new ResourceLocation(tag.getString("Processors"));
    }

    private static StructureProcessorList loadProcessors(StructurePieceSerializationContext context, CompoundTag tag) {
        ResourceLocation id = processorId(tag);
        StructureProcessorList list = context.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST).get(id);
        if (list == null) {
            throw new IllegalStateException("Missing saved structure processor list " + id);
        }
        return list;
    }

    private static StructurePlaceSettings settings(Rotation rotation, StructureProcessorList processors) {
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setKeepLiquids(true)
                .setKnownShape(true).addProcessor(CHUNK_CLIP);
        processors.list().forEach(settings::addProcessor);
        return settings;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rotation", placeSettings.getRotation().name());
        tag.putString("Processors", processors.toString());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox bounds, ChunkPos chunk, BlockPos pivot) {
        StructurePlaceSettings settings = placeSettings.copy().setBoundingBox(bounds);
        template.placeInWorld(level, templatePosition, pivot, settings, random, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random,
                                    BoundingBox bounds) {
    }

    private static final class ChunkClipProcessor extends BlockIgnoreProcessor {
        private ChunkClipProcessor() {
            super(List.of());
        }

        @Override
        @Nullable
        public StructureTemplate.StructureBlockInfo process(LevelReader level, BlockPos origin, BlockPos pivot,
                                                            StructureTemplate.StructureBlockInfo original,
                                                            StructureTemplate.StructureBlockInfo transformed,
                                                            StructurePlaceSettings settings,
                                                            @Nullable StructureTemplate template) {
            BoundingBox bounds = settings.getBoundingBox();
            return bounds == null || bounds.isInside(transformed.pos()) ? transformed : null;
        }

        @Override
        @Nullable
        public StructureTemplate.StructureEntityInfo processEntity(LevelReader level, BlockPos origin,
                                                                   StructureTemplate.StructureEntityInfo original,
                                                                   StructureTemplate.StructureEntityInfo transformed,
                                                                   StructurePlaceSettings settings, StructureTemplate template) {
            BoundingBox bounds = settings.getBoundingBox();
            return bounds == null || bounds.isInside(transformed.blockPos) ? transformed : null;
        }
    }
}
