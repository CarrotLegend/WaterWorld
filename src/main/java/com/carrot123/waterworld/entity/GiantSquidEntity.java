package com.carrot123.waterworld.entity;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;

public final class GiantSquidEntity extends Monster {
    private static final String LANDING_COOLDOWN = "LandingCooldown";
    private static final String SURFACE_MODE = "SurfaceMode";
    private static final int LANDING_DELAY = 20;
    private static final int CONTACT_DELAY = 10;
    private static final double MAX_HEALTH = 1200.0D;
    private static final double SUPPORT_PROBE = 0.02D;
    private static final double SWEEP_STEP = 0.5D;
    private static final double MAX_POUNCE_SPEED = 1.4D;
    private static final double AIR_VERTICAL_DRAG = 0.98D;
    private static final double AIR_HORIZONTAL_DRAG = 0.91D;
    private static final double FLOAT_DEPTH_FACTOR = 0.35D;
    private static final double SURFACE_TOLERANCE = 0.10D;
    private static final double SWIM_SPEED = 0.34D;
    private final ServerBossEvent boss = new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final Map<UUID, Long> contactCooldowns = new HashMap<>();
    private Movement movement = Movement.FALLING;
    private int landingCooldown;

    public GiantSquidEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier attributes() {
        AttributeSupplier defaults = createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ARMOR, 5.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 0.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .build();
        Map<Attribute, AttributeInstance> instances = new IdentityHashMap<>();
        for (Attribute attribute : ForgeRegistries.ATTRIBUTES.getValues()) {
            AttributeInstance instance = defaults.createInstance(ignored -> {}, attribute);
            if (instance != null) {
                if (attribute == Attributes.MAX_HEALTH) {
                    AttributeInstance health = healthAttribute(ignored -> {});
                    health.replaceFrom(instance);
                    instance = health;
                }
                instances.put(attribute, instance);
            }
        }
        return new AttributeSupplier(instances) {
            @Override
            public AttributeInstance createInstance(Consumer<AttributeInstance> onDirty, Attribute attribute) {
                if (attribute != Attributes.MAX_HEALTH) {
                    return super.createInstance(onDirty, attribute);
                }
                AttributeInstance health = healthAttribute(onDirty);
                health.replaceFrom(instances.get(attribute));
                return health;
            }
        };
    }

    private static AttributeInstance healthAttribute(Consumer<AttributeInstance> onDirty) {
        return new AttributeInstance(Attributes.MAX_HEALTH, onDirty) {
            @Override
            public double getValue() {
                double base = getBaseValue();
                for (AttributeModifier modifier : getModifiers(AttributeModifier.Operation.ADDITION)) {
                    base += modifier.getAmount();
                }
                double total = base;
                for (AttributeModifier modifier : getModifiers(AttributeModifier.Operation.MULTIPLY_BASE)) {
                    total += base * modifier.getAmount();
                }
                for (AttributeModifier modifier : getModifiers(AttributeModifier.Operation.MULTIPLY_TOTAL)) {
                    total *= 1.0D + modifier.getAmount();
                }
                return Double.isNaN(total) ? 1.0D : Mth.clamp(total, 1.0D, MAX_HEALTH);
            }
        };
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        double range = getAttributeValue(Attributes.FOLLOW_RANGE);
        double bestDistance = range * range;
        Player nearest = null;
        for (ServerPlayer candidate : server.players()) {
            if (validPlayer(candidate)) {
                double distance = distanceToSqr(candidate);
                if (distance < bestDistance || (nearest == null && distance == bestDistance)) {
                    nearest = candidate;
                    bestDistance = distance;
                }
            }
        }
        if (nearest != getTarget()) {
            setTarget(nearest);
        }
        if (getTarget() instanceof Player player && validPlayer(player)) {
            face(player);
        }
        long now = server.getGameTime();
        contactCooldowns.values().removeIf(next -> next <= now);
    }

    private static boolean validPlayer(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private void face(Player player) {
        double dx = player.getX() - getX();
        double dz = player.getZ() - getZ();
        double height = player.getEyeY() - getEyeY();
        double horizontal = Math.hypot(dx, dz);
        if (horizontal > 1.0E-6D) {
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(yaw);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
        }
        setXRot(movement == Movement.WATER ? 0.0F : (float) (-Mth.atan2(height, horizontal) * Mth.RAD_TO_DEG));
    }

    @Override
    public void travel(Vec3 input) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (!isAlive() || isNoAi()) {
            super.travel(input);
            return;
        }
        checkContacts(server);
        if (movement == Movement.POUNCING) {
            moveInFlight(server);
            return;
        }
        WaterContact water = findWater();
        if (water.wet() && (!onGround() || water.centerWet())) {
            if (movement != Movement.WATER) {
                beginCooldown(Movement.WATER);
            }
            swimAtSurface(server, water);
            return;
        }
        if (movement == Movement.GROUND) {
            waitOnGround(server);
            return;
        }
        if (movement == Movement.WATER) {
            movement = Movement.FALLING;
        }
        moveInFlight(server);
    }

    private void waitOnGround(ServerLevel server) {
        move(MoverType.SELF, new Vec3(0.0D, -SUPPORT_PROBE, 0.0D));
        if (!onGround()) {
            movement = Movement.FALLING;
            setDeltaMovement(0.0D, -SUPPORT_PROBE, 0.0D);
            return;
        }
        Player target = countCooldown();
        if (target == null) {
            setDeltaMovement(Vec3.ZERO);
        } else {
            launch(target);
            moveInFlight(server);
        }
    }

    private void swimAtSurface(ServerLevel server, WaterContact water) {
        Vec3 previous = getDeltaMovement();
        double error = water.hasSurface() ? water.surface() - getBbHeight() * FLOAT_DEPTH_FACTOR - getY() : 1.0D;
        boolean shallowWater = onGround() && error < 0.0D && water.hasSurface();
        boolean atSurface = water.hasSurface() && (Math.abs(error) <= SURFACE_TOLERANCE || shallowWater);
        if (atSurface) {
            Player target = countCooldown();
            if (target != null) {
                launch(target);
                moveInFlight(server);
                return;
            }
        }
        Vec3 direction = horizontalTarget();
        double speed = atSurface ? SWIM_SPEED : SWIM_SPEED * 0.45D;
        double vertical = Mth.clamp(error * 0.45D - previous.y * 0.25D, -0.18D, 0.32D);
        Vec3 motion = new Vec3(direction.x * speed, vertical, direction.z * speed);
        Vec3 position = position();
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        setDeltaMovement(position().subtract(position));
        checkContacts(server);
    }

    private Vec3 horizontalTarget() {
        if (!(getTarget() instanceof Player player) || !validPlayer(player)) {
            return Vec3.ZERO;
        }
        Vec3 offset = new Vec3(player.getX() - getX(), 0.0D, player.getZ() - getZ());
        return offset.lengthSqr() <= 1.0D ? offset : offset.normalize();
    }

    @Nullable
    private Player countCooldown() {
        if (landingCooldown > 0) {
            landingCooldown--;
        }
        if (landingCooldown == 0 && getTarget() instanceof Player player && validPlayer(player)) {
            return player;
        }
        return null;
    }

    private void beginCooldown(Movement next) {
        movement = next;
        landingCooldown = LANDING_DELAY;
        setDeltaMovement(Vec3.ZERO);
    }

    private WaterContact findWater() {
        AABB box = getBoundingBox().deflate(1.0E-4D);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean wet = false;
        boolean centerWet = false;
        double surface = Double.NEGATIVE_INFINITY;
        int centerX = Mth.floor(getX());
        int centerZ = Mth.floor(getZ());
        for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
            for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                for (int y = Mth.floor(box.minY); y <= Mth.floor(box.maxY); y++) {
                    pos.set(x, y, z);
                    if (!level().hasChunkAt(pos)) {
                        continue;
                    }
                    FluidState fluid = level().getFluidState(pos);
                    if (!fluid.is(FluidTags.WATER)) {
                        continue;
                    }
                    double top = y + fluid.getHeight(level(), pos);
                    if (top <= box.minY) {
                        continue;
                    }
                    wet = true;
                    centerWet |= x == centerX && z == centerZ;
                    if (!level().getFluidState(pos.above()).is(FluidTags.WATER)) {
                        surface = Math.max(surface, top);
                    }
                }
            }
        }
        return new WaterContact(wet, centerWet, surface);
    }

    private void launch(Player player) {
        double gravity = gravity();
        double apex = 1 + getRandom().nextInt(8);
        double initialY = launchSpeed(apex, gravity);
        double remaining = initialY;
        double displacement = 0.0D;
        double horizontalFactor = 1.0D;
        double reach = 0.0D;
        for (int tick = 0; tick < 160; tick++) {
            displacement += remaining;
            reach += horizontalFactor;
            horizontalFactor *= AIR_HORIZONTAL_DRAG;
            if (displacement <= 0.0D) {
                break;
            }
            remaining = nextVerticalSpeed(remaining, gravity);
        }
        Vec3 horizontal = new Vec3(player.getX() - getX(), 0, player.getZ() - getZ());
        double distance = horizontal.horizontalDistance();
        double speed = Math.min(MAX_POUNCE_SPEED, distance / reach);
        Vec3 direction = horizontal.normalize();
        setDeltaMovement(direction.x * speed, initialY, direction.z * speed);
        movement = Movement.POUNCING;
        setOnGround(false);
        hasImpulse = true;
    }

    private static double launchSpeed(double height, double gravity) {
        double low = 0.0D;
        double high = height;
        for (int iteration = 0; iteration < 24; iteration++) {
            double middle = (low + high) * 0.5D;
            double rise = 0.0D;
            for (double speed = middle; speed > 0.0D; speed = nextVerticalSpeed(speed, gravity)) {
                rise += speed;
                if (rise >= height) {
                    break;
                }
            }
            if (rise < height) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    private double gravity() {
        return Math.max(0.001D, getAttributeValue(ForgeMod.ENTITY_GRAVITY.get()));
    }

    private static double nextVerticalSpeed(double speed, double gravity) {
        return (speed - gravity) * AIR_VERTICAL_DRAG;
    }

    private void moveInFlight(ServerLevel server) {
        Vec3 motion = getDeltaMovement();
        int steps = Math.max(1, Mth.ceil(motion.length() / SWEEP_STEP));
        Vec3 step = motion.scale(1.0D / steps);
        boolean hitX = false;
        boolean hitZ = false;
        boolean hitCeiling = false;
        for (int index = 0; index < steps; index++) {
            double x = getX();
            double z = getZ();
            move(MoverType.SELF, step);
            checkContacts(server);
            if (step.y < 0.0D) {
                WaterContact water = findWater();
                if (onGround() && !water.centerWet()) {
                    beginCooldown(Movement.GROUND);
                    return;
                }
                if (water.wet() && water.hasSurface() && getY() <= water.surface()) {
                    beginCooldown(Movement.WATER);
                    return;
                }
                if (onGround()) {
                    beginCooldown(water.wet() ? Movement.WATER : Movement.GROUND);
                    return;
                }
            }
            hitCeiling |= step.y > 0.0D && verticalCollision;
            hitX |= Math.abs(getX() - x - step.x) > 1.0E-6D;
            hitZ |= Math.abs(getZ() - z - step.z) > 1.0E-6D;
            step = new Vec3(hitX ? 0.0D : step.x, hitCeiling ? 0.0D : step.y, hitZ ? 0.0D : step.z);
        }
        setDeltaMovement(hitX ? 0.0D : motion.x * AIR_HORIZONTAL_DRAG,
                nextVerticalSpeed(hitCeiling ? 0.0D : motion.y, gravity()),
                hitZ ? 0.0D : motion.z * AIR_HORIZONTAL_DRAG);
    }

    private void checkContacts(ServerLevel server) {
        long now = server.getGameTime();
        for (Player player : server.getEntitiesOfClass(Player.class, getBoundingBox(), GiantSquidEntity::validPlayer)) {
            if (contactCooldowns.getOrDefault(player.getUUID(), Long.MIN_VALUE) <= now && hasLineOfSight(player)) {
                contactCooldowns.put(player.getUUID(), now + CONTACT_DELAY);
                player.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            boss.setProgress(getHealth() / getMaxHealth());
            if (!isAlive()) {
                boss.removeAllPlayers();
            }
        }
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        boss.setName(getDisplayName());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isAlive()) {
            boss.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        boss.removePlayer(player);
    }

    @Override
    public void onRemovedFromWorld() {
        boss.removeAllPlayers();
        super.onRemovedFromWorld();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (movement == Movement.GROUND || movement == Movement.WATER) {
            tag.putInt(LANDING_COOLDOWN, landingCooldown);
            tag.putBoolean(SURFACE_MODE, movement == Movement.WATER);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPersistenceRequired();
        boss.setName(getDisplayName());
        boss.setProgress(getHealth() / getMaxHealth());
        movement = !tag.contains(LANDING_COOLDOWN) ? Movement.FALLING
                : tag.getBoolean(SURFACE_MODE) ? Movement.WATER : Movement.GROUND;
        landingCooldown = Mth.clamp(tag.getInt(LANDING_COOLDOWN), 0, LANDING_DELAY);
    }

    private enum Movement {
        FALLING, GROUND, WATER, POUNCING
    }

    private record WaterContact(boolean wet, boolean centerWet, double surface) {
        boolean hasSurface() {
            return Double.isFinite(surface);
        }
    }
}
