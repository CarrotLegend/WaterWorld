package com.carrot123.waterworld.worldgen.structure;

import com.carrot123.waterworld.worldgen.OceanWorld;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.slf4j.Logger;

public final class CityGroupPlanner {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_ANCHORS = 12;
    private static final int MIN_REALIZED_BUILDINGS = 8;
    private static final int PREFERRED_ATTEMPTS = 32;
    private static final int FALLBACK_ATTEMPTS = 16;
    private static final int REGION_GUARD = 3;
    private static final ResourceLocation SHALLOW = id("shallow_city");
    private static final ResourceLocation DEEP = id("deep_city");
    private static final Set<ResourceLocation> ALLOWED = Set.of(
            id("shallow_city_small"), id("shallow_city_medium"), id("shallow_city_large"),
            id("deep_city_small"), id("deep_city_medium"), id("deep_city_large"));
    private static final Map<ServerLevel, WorldPlans> WORLDS = new WeakHashMap<>();

    private CityGroupPlanner() {
    }

    public static boolean isWaterworldSave(ServerLevel level) {
        return OceanWorld.isOcean(level.dimension().equals(Level.OVERWORLD) ? level : level.getServer().overworld());
    }

    public static boolean isCity(Holder<Structure> structure) {
        return structure.unwrapKey().map(key -> ALLOWED.contains(key.location())).orElse(false);
    }

    public static void createStart(ServerLevel level, ChunkGenerator generator, StructureManager manager,
                                   ChunkAccess chunk, StructureTemplateManager templates) {
        WorldPlans world = plansFor(level);
        ChunkPos pos = chunk.getPos();
        Region region = Region.containing(pos, world.regionSize());
        Building building = world.layout(level, generator, templates, region).get(pos.toLong());
        if (building == null) {
            return;
        }
        Structure structure = structures(level).get(building.structure());
        if (!(structure instanceof RandomNbtStructure city) || !ALLOWED.contains(building.structure())) {
            return;
        }
        SectionPos section = SectionPos.bottomOf(chunk);
        StructureStart existing = manager.getStartForStructure(section, city, chunk);
        if (existing != null && existing.isValid()) {
            return;
        }
        Structure.GenerationContext context = context(level, generator, templates, pos);
        city.createPiece(context, building.template()).ifPresent(piece -> {
            StructurePiecesBuilder pieces = new StructurePiecesBuilder();
            pieces.addPiece(piece);
            StructureStart start = new StructureStart(city, pos, existing == null ? 0 : existing.getReferences(), pieces.build());
            manager.setStartForStructure(section, city, start, chunk);
            LOGGER.debug("Created {} template {} in city region {}, {} at {}", building.structure(),
                    building.template().template(), region.x(), region.z(), pos);
        });
    }

    public static Pair<BlockPos, Holder<Structure>> locate(ServerLevel level, ChunkGenerator generator,
                                                           HolderSet<Structure> requested, BlockPos origin,
                                                           int radius, boolean skipKnown) {
        WorldPlans world = plansFor(level);
        ChunkPos center = new ChunkPos(origin);
        Region min = Region.containing(new ChunkPos(center.x - radius, center.z - radius), world.regionSize());
        Region max = Region.containing(new ChunkPos(center.x + radius, center.z + radius), world.regionSize());
        List<Region> regions = new ArrayList<>();
        for (int x = min.x(); x <= max.x(); x++) {
            for (int z = min.z(); z <= max.z(); z++) {
                regions.add(new Region(x, z, world.regionSize()));
            }
        }
        regions.sort(Comparator.comparingDouble((Region region) -> region.distanceSquared(origin))
                .thenComparingInt(Region::x).thenComparingInt(Region::z));

        Registry<Structure> registry = structures(level);
        Set<ResourceLocation> expected = requested.stream().filter(CityGroupPlanner::isCity)
                .map(holder -> holder.unwrapKey().orElseThrow().location()).collect(Collectors.toSet());
        StructureManager manager = level.structureManager();
        Pair<BlockPos, Holder<Structure>> nearest = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (Region region : regions) {
            if (region.distanceSquared(origin) > bestDistance) {
                break;
            }
            List<Building> candidates = world.layout(level, generator, level.getServer().getStructureManager(), region)
                    .values().stream().filter(building -> expected.contains(building.structure()))
                    .filter(building -> Math.abs(building.chunk().x - center.x) <= radius
                            && Math.abs(building.chunk().z - center.z) <= radius)
                    .sorted(Comparator.comparingDouble((Building building) -> distanceSquared(origin, building.template().center()))
                            .thenComparingLong(building -> building.chunk().toLong())).toList();
            for (Building building : candidates) {
                double distance = distanceSquared(origin, building.template().center());
                if (distance >= bestDistance) {
                    break;
                }
                Optional<Holder.Reference<Structure>> holder = registry.getHolder(
                        ResourceKey.create(Registries.STRUCTURE, building.structure()));
                if (holder.isEmpty()) {
                    continue;
                }
                ChunkPos pos = building.chunk();
                ChunkAccess chunk = level.getChunk(pos.x, pos.z, ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = manager.getStartForStructure(SectionPos.bottomOf(chunk), holder.get().value(), chunk);
                if (start != null && start.isValid() && (!skipKnown || start.canBeReferenced())) {
                    nearest = Pair.of(building.template().center(), holder.get());
                    bestDistance = distance;
                    break;
                }
            }
        }
        if (nearest != null && skipKnown) {
            ChunkPos pos = new ChunkPos(nearest.getFirst());
            ChunkAccess chunk = level.getChunk(pos.x, pos.z, ChunkStatus.STRUCTURE_STARTS);
            StructureStart start = manager.getStartForStructure(SectionPos.bottomOf(chunk), nearest.getSecond().value(), chunk);
            if (start != null && start.isValid()) {
                manager.addReference(start);
            }
        }
        return nearest;
    }

    private static WorldPlans plansFor(ServerLevel level) {
        synchronized (WORLDS) {
            return WORLDS.computeIfAbsent(level, WorldPlans::new);
        }
    }

    private static Map<Long, Building> plan(ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates,
                                            Region region, List<Group> groups) {
        List<Group> active = groups.stream().filter(group -> random(level.getSeed(), region, group.placement().groupSalt())
                .nextFloat() < group.placement().groupFrequency()).toList();
        if (active.isEmpty()) {
            return Map.of();
        }
        WorldgenRandom order = random(level.getSeed(), region, 31968611);
        int firstGroup = order.nextInt(active.size());
        List<Building> best = List.of();
        int bestTarget = 0;
        for (int attempt = 0; attempt < MAX_ANCHORS; attempt++) {
            Group group = active.get((firstGroup + attempt) % active.size());
            CityGroupPlacement settings = group.placement();
            WorldgenRandom countRandom = random(level.getSeed(), region, settings.groupSalt() ^ 0x21F82BD);
            int target = settings.minCount() + countRandom.nextInt(settings.maxCount() - settings.minCount() + 1);
            WorldgenRandom random = random(level.getSeed(), region, settings.groupSalt() ^ (0x3851CF + attempt * 47));
            int margin = region.size() / 4;
            ChunkPos anchor = new ChunkPos(region.x() * region.size() + margin + random.nextInt(region.size() - margin * 2),
                    region.z() * region.size() + margin + random.nextInt(region.size() - margin * 2));
            List<Building> layout = planGroup(context(level, generator, templates, anchor), group, region, anchor, target, random);
            if (layout.size() > best.size()) {
                best = layout;
                bestTarget = target;
            }
            if (layout.size() == target) {
                best = layout;
                bestTarget = target;
                break;
            }
        }
        LOGGER.debug("City region {}, {} planned {} of {} buildings", region.x(), region.z(), best.size(), bestTarget);
        int minimum = Math.min(MIN_REALIZED_BUILDINGS, bestTarget);
        if (best.isEmpty() || best.size() < minimum) {
            return Map.of();
        }
        return best.stream().collect(Collectors.toUnmodifiableMap(building -> building.chunk().toLong(),
                building -> building));
    }

    private static List<Building> planGroup(Structure.GenerationContext context, Group group, Region region, ChunkPos anchor,
                                             int target, WorldgenRandom random) {
        CityGroupPlacement settings = group.placement();
        List<Building> buildings = new ArrayList<>(target);
        for (int slot = 0; slot < target; slot++) {
            Choice choice = group.select(random);
            RandomNbtStructure city = (RandomNbtStructure) choice.structure().value();
            ResourceLocation templateId = city.selectTemplate(random);
            Optional<BoundingBox> relative = city.templateBounds(context, templateId);
            if (relative.isEmpty()) {
                continue;
            }
            int attempts = buildings.isEmpty() ? 1 : PREFERRED_ATTEMPTS + FALLBACK_ATTEMPTS;
            LongOpenHashSet sampled = new LongOpenHashSet(attempts);
            for (int attempt = 0; attempt < attempts; attempt++) {
                int maxGap = attempt < PREFERRED_ATTEMPTS ? settings.preferredGap() : settings.maxGap();
                ChunkPos pos = buildings.isEmpty() ? anchor
                        : attachedChunk(random, buildings.get(random.nextInt(buildings.size())).template().bounds(),
                                relative.get(), settings.minGap(), maxGap);
                BoundingBox footprint = RandomNbtStructure.footprint(relative.get(), pos);
                if (!region.contains(footprint, Math.max(REGION_GUARD, (settings.minGap() + 1) / 2))
                        || !fitsGroup(buildings, pos, footprint, settings.minGap(), maxGap)
                        || !sampled.add(pos.toLong())) {
                    continue;
                }
                Optional<RandomNbtStructure.PlannedTemplate> planned = city.planTemplate(context, templateId, relative.get(), pos);
                if (planned.isPresent() && city.acceptsStartBiome(context, planned.get().center())) {
                    buildings.add(new Building(choice.structure().unwrapKey().orElseThrow().location(), pos, planned.get()));
                    break;
                }
            }
            if (buildings.isEmpty()) {
                return List.of();
            }
        }
        return buildings;
    }

    private static ChunkPos attachedChunk(WorldgenRandom random, BoundingBox parent, BoundingBox child, int minGap, int maxGap) {
        int gap = minGap + random.nextInt(maxGap - minGap + 1);
        int width = child.getXSpan();
        int depth = child.getZSpan();
        int left = (width - 1) / 2;
        int front = (depth - 1) / 2;
        int side = random.nextInt(4);
        int x;
        int z;
        if (side < 2) {
            x = side == 0 ? parent.maxX() + 1 + gap + left : parent.minX() - gap - width + left;
            z = parent.minZ() + random.nextInt(parent.getZSpan());
        } else {
            z = side == 2 ? parent.maxZ() + 1 + gap + front : parent.minZ() - gap - depth + front;
            x = parent.minX() + random.nextInt(parent.getXSpan());
        }
        return new ChunkPos(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    }

    private static boolean fitsGroup(List<Building> buildings, ChunkPos pos, BoundingBox footprint, int minGap, int maxGap) {
        boolean connected = buildings.isEmpty();
        for (Building building : buildings) {
            BoundingBox other = building.template().bounds();
            int gapX = Math.max(footprint.minX() - other.maxX(), other.minX() - footprint.maxX()) - 1;
            int gapZ = Math.max(footprint.minZ() - other.maxZ(), other.minZ() - footprint.maxZ()) - 1;
            if (building.chunk().equals(pos) || Math.max(gapX, gapZ) < minGap) {
                return false;
            }
            if ((gapX < 0 || gapZ < 0) && Math.max(gapX, gapZ) <= maxGap) {
                connected = true;
            }
        }
        return connected;
    }

    private static Structure.GenerationContext context(ServerLevel level, ChunkGenerator generator,
                                                        StructureTemplateManager templates, ChunkPos pos) {
        return new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                level.getChunkSource().randomState(), templates, level.getSeed(), pos, level, biome -> true);
    }

    private static WorldgenRandom random(long seed, Region region, int salt) {
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureWithSalt(seed, region.x(), region.z(), salt);
        return random;
    }

    private static Registry<Structure> structures(ServerLevel level) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE);
    }

    public static double distanceSquared(BlockPos left, BlockPos right) {
        double x = (double) left.getX() - right.getX();
        double z = (double) left.getZ() - right.getZ();
        return x * x + z * z;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("waterworld", path);
    }

    private record Region(int x, int z, int size) {
        static Region containing(ChunkPos chunk, int size) {
            return new Region(Math.floorDiv(chunk.x, size), Math.floorDiv(chunk.z, size), size);
        }

        boolean contains(BoundingBox bounds, int margin) {
            int width = size * 16;
            int minX = x * width;
            int minZ = z * width;
            return bounds.minX() >= minX + margin && bounds.maxX() < minX + width - margin
                    && bounds.minZ() >= minZ + margin && bounds.maxZ() < minZ + width - margin;
        }

        double distanceSquared(BlockPos pos) {
            int width = size * 16;
            int minX = x * width;
            int minZ = z * width;
            int dx = Math.max(0, Math.max(minX - pos.getX(), pos.getX() - (minX + width - 1)));
            int dz = Math.max(0, Math.max(minZ - pos.getZ(), pos.getZ() - (minZ + width - 1)));
            return (double) dx * dx + (double) dz * dz;
        }
    }

    private record Building(ResourceLocation structure, ChunkPos chunk, RandomNbtStructure.PlannedTemplate template) {
    }

    private record Choice(Holder<Structure> structure, int weight) {
    }

    private record Group(CityGroupPlacement placement, List<Choice> choices, int totalWeight) {
        Choice select(WorldgenRandom random) {
            int roll = random.nextInt(totalWeight);
            for (Choice choice : choices) {
                roll -= choice.weight();
                if (roll < 0) {
                    return choice;
                }
            }
            throw new IllegalStateException("City structure weights do not match their total");
        }
    }

    private static final class WorldPlans {
        private final List<Group> groups;
        private final Cache<Region, Map<Long, Building>> layouts = CacheBuilder.newBuilder().maximumSize(256).build();

        private WorldPlans(ServerLevel level) {
            Registry<StructureSet> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
            List<Group> available = new ArrayList<>(2);
            for (ResourceLocation id : List.of(SHALLOW, DEEP)) {
                StructureSet set = registry.get(id);
                if (set == null || !(set.placement() instanceof CityGroupPlacement placement)) {
                    continue;
                }
                String prefix = id.equals(SHALLOW) ? "shallow_city_" : "deep_city_";
                List<Choice> choices = set.structures().stream().filter(entry -> isCity(entry.structure()))
                        .filter(entry -> entry.structure().unwrapKey().orElseThrow().location().getPath().startsWith(prefix))
                        .filter(entry -> entry.structure().value() instanceof RandomNbtStructure)
                        .filter(entry -> entry.weight() > 0)
                        .map(entry -> new Choice(entry.structure(), entry.weight())).toList();
                long total = choices.stream().mapToLong(Choice::weight).sum();
                if (!choices.isEmpty() && total <= Integer.MAX_VALUE) {
                    available.add(new Group(placement, choices, (int) total));
                }
            }
            if (available.size() == 2 && available.get(0).placement().regionSize() != available.get(1).placement().regionSize()) {
                LOGGER.error("Shallow and deep city structure sets must have the same region_size_chunks");
                available.clear();
            }
            groups = List.copyOf(available);
        }

        private int regionSize() {
            return groups.isEmpty() ? 32 : groups.get(0).placement().regionSize();
        }

        private Map<Long, Building> layout(ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates, Region region) {
            return layouts.asMap().computeIfAbsent(region, key -> plan(level, generator, templates, key, groups));
        }
    }
}
