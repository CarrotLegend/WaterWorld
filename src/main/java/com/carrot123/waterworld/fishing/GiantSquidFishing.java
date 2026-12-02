package com.carrot123.waterworld.fishing;

import com.carrot123.waterworld.entity.GiantSquidEntity;
import com.carrot123.waterworld.registry.ModEntities;
import com.carrot123.waterworld.registry.ModItems;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waterworld")
public final class GiantSquidFishing {
    private static final String SUMMON_ATTEMPT = "WaterWorldGiantSquidSummon";
    private static final int SEARCH_RADIUS = 2;
    private static final List<BlockPos> NEARBY_COLUMNS =
            BlockPos.betweenClosedStream(-SEARCH_RADIUS, 0, -SEARCH_RADIUS, SEARCH_RADIUS, 0, SEARCH_RADIUS)
                    .filter(pos -> pos.getX() * pos.getX() + pos.getZ() * pos.getZ() <= SEARCH_RADIUS * SEARCH_RADIUS)
                    .map(BlockPos::immutable)
                    .sorted(Comparator.comparingInt(pos -> pos.getX() * pos.getX() + pos.getZ() * pos.getZ()))
                    .toList();

    private GiantSquidFishing() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFishCaught(ItemFishedEvent event) {
        FishingHook hook = event.getHookEntity();
        if (!(event.getEntity() instanceof ServerPlayer player) || !(hook.level() instanceof ServerLevel level)
                || !validCatch(player, hook) || hook.getPersistentData().getBoolean(SUMMON_ATTEMPT)) {
            return;
        }
        Vec3 origin = hook.position();
        if (!Double.isFinite(surfaceAt(level, origin.x, origin.z, origin.y))) {
            return;
        }
        ItemStack bait = player.getOffhandItem();
        hook.getPersistentData().putBoolean(SUMMON_ATTEMPT, true);
        boolean committed = false;
        try {
            GiantSquidEntity squid = ModEntities.GIANT_SQUID.get().create(level);
            if (squid == null || !placeAtSurface(level, squid, origin, player.getYRot())
                    || !level.addFreshEntity(squid) || squid.isRemoved()) {
                return;
            }
            squid.setTarget(player);
            if (squid.isRemoved() || !validCatch(player, hook) || player.getOffhandItem() != bait) {
                squid.discard();
                return;
            }
            bait.shrink(1);
            event.setCanceled(true);
            committed = true;
            level.playSound(null, squid.getX(), squid.getY(), squid.getZ(), SoundEvents.SQUID_SQUIRT,
                    SoundSource.HOSTILE, 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.SPLASH, squid.getX(), squid.getY(), squid.getZ(),
                    28, 0.6D, 0.15D, 0.6D, 0.16D);
        } finally {
            if (!committed) {
                hook.getPersistentData().remove(SUMMON_ATTEMPT);
            }
        }
    }

    private static boolean validCatch(ServerPlayer player, FishingHook hook) {
        return player.isAlive() && player.level() == hook.level() && player.fishing == hook
                && hook.getPlayerOwner() == player && !hook.isRemoved() && hook.getHookedIn() == null
                && !hook.onGround() && !hook.horizontalCollision
                && player.getMainHandItem().canPerformAction(ToolActions.FISHING_ROD_CAST)
                && player.getOffhandItem().is(ModItems.GIANT_INK_SAC.get());
    }

    private static boolean placeAtSurface(ServerLevel level, GiantSquidEntity squid, Vec3 origin, float yaw) {
        for (BlockPos offset : NEARBY_COLUMNS) {
            double x = origin.x + offset.getX();
            double z = origin.z + offset.getZ();
            double height = surfaceAt(level, x, z, origin.y);
            if (Double.isFinite(height)) {
                squid.moveTo(x, height, z, yaw, 0.0F);
                if (isSafe(level, squid)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double surfaceAt(ServerLevel level, double x, double z, double referenceY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(referenceY), Mth.floor(z));
        if (!level.hasChunkAt(pos)) {
            return Double.NaN;
        }
        double nearest = Double.NaN;
        for (int y = Mth.floor(referenceY) - SEARCH_RADIUS; y <= Mth.floor(referenceY) + SEARCH_RADIUS; y++) {
            pos.setY(y);
            FluidState fluid = level.getFluidState(pos);
            if (fluid.is(FluidTags.WATER) && !level.getFluidState(pos.above()).is(FluidTags.WATER)) {
                double surface = y + fluid.getHeight(level, pos);
                if (!Double.isFinite(nearest) || Math.abs(surface - referenceY) < Math.abs(nearest - referenceY)) {
                    nearest = surface;
                }
            }
        }
        return nearest;
    }

    private static boolean isSafe(ServerLevel level, GiantSquidEntity squid) {
        AABB box = squid.getBoundingBox();
        WorldBorder border = level.getWorldBorder();
        return box.minY >= level.getMinBuildHeight() && box.maxY <= level.getMaxBuildHeight()
                && box.minX >= border.getMinX() && box.maxX <= border.getMaxX()
                && box.minZ >= border.getMinZ() && box.maxZ <= border.getMaxZ()
                && level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                && level.noCollision(squid, box);
    }
}
