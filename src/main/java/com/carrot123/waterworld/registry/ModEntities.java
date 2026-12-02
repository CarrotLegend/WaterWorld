package com.carrot123.waterworld.registry;

import com.carrot123.waterworld.entity.GeneratorEelEntity;
import com.carrot123.waterworld.entity.GiantSquidEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final RegistryObject<EntityType<GeneratorEelEntity>> GENERATOR_EEL = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "generator_eel"), Registries.ENTITY_TYPE, "waterworld");
    public static final RegistryObject<EntityType<GiantSquidEntity>> GIANT_SQUID = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "giant_squid"), Registries.ENTITY_TYPE, "waterworld");

    private ModEntities() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, GENERATOR_EEL.getId(),
                () -> EntityType.Builder.<GeneratorEelEntity>of(GeneratorEelEntity::new, MobCategory.MISC)
                        .sized(0.25F, 1.1F).noSummon().fireImmune().clientTrackingRange(8).updateInterval(1)
                        .build(GENERATOR_EEL.getId().toString()));
        event.register(Registries.ENTITY_TYPE, GIANT_SQUID.getId(),
                () -> EntityType.Builder.of(GiantSquidEntity::new, MobCategory.MONSTER)
                        .sized(EntityType.SQUID.getWidth() * 2.0F, EntityType.SQUID.getHeight() * 2.0F)
                        .clientTrackingRange(8).updateInterval(1)
                        .build(GIANT_SQUID.getId().toString()));
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GIANT_SQUID.get(), GiantSquidEntity.attributes());
    }
}
