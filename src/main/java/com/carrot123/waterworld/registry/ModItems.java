package com.carrot123.waterworld.registry;

import com.carrot123.waterworld.item.BigKettleItem;
import com.carrot123.waterworld.item.ElectricEelGeneratorItem;
import com.carrot123.waterworld.item.GiantInkSacItem;
import com.carrot123.waterworld.item.LuckyRouletteItem;
import com.carrot123.waterworld.item.DivingInstrumentItem;
import com.carrot123.waterworld.item.OxygenMachineItem;
import com.carrot123.waterworld.item.RecyclingStationItem;
import com.carrot123.waterworld.item.ScratchCardItem;
import com.carrot123.waterworld.item.SeawaterFilterItem;
import com.carrot123.waterworld.item.armor.DivingSuitItem;
import com.carrot123.waterworld.item.armor.DivingSuitMaterial;
import com.carrot123.waterworld.item.oxygen.ManualAirCompressorItem;
import com.carrot123.waterworld.item.oxygen.OxygenTankItem;
import com.carrot123.waterworld.item.oxygen.OxygenTankType;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModItems {
    public static final RegistryObject<Item> SCRATCH_CARD = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "scratch_card"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> DIAMOND_SCRATCH_CARD = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "diamond_scratch_card"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> NETHERITE_SCRATCH_CARD = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "netherite_scratch_card"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> NETHER_STAR_SCRATCH_CARD = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "nether_star_scratch_card"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> BIG_KETTLE = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "big_kettle"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> GIANT_SQUID_SPAWN_EGG = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "giant_squid_spawn_egg"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> GIANT_INK_SAC = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "giant_ink_sac"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> FISH_SKIN = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "fish_skin"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> SCRAP_IRON = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "scrap_iron"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> SCREW = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "screw"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> RECYCLING_HAMMER = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "recycling_hammer"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> PRESSURE_GAUGE = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "pressure_gauge"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> DIVING_COMPUTER = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "diving_computer"), Registries.ITEM, "waterworld");
    public static final RegistryObject<Item> TITANIUM_ALLOY_INGOT = RegistryObject.create(
            ResourceLocation.fromNamespaceAndPath("waterworld", "titanium_alloy_ingot"), Registries.ITEM, "waterworld");

    @SubscribeEvent
    public static void registerItems(RegisterEvent event) {
        event.register(Registries.ITEM, ModBlocks.FISH_SELLING_BOX.getId(),
                () -> new BlockItem(ModBlocks.FISH_SELLING_BOX.get(), new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, GIANT_SQUID_SPAWN_EGG.getId(), () ->
                new ForgeSpawnEggItem(ModEntities.GIANT_SQUID, 0x191A31, 0x9172B5, new Item.Properties()));
        event.register(Registries.ITEM, GIANT_INK_SAC.getId(), GiantInkSacItem::new);
        event.register(Registries.ITEM, FISH_SKIN.getId(), () -> new Item(new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, ModBlocks.LUCKY_ROULETTE.getId(),
                () -> new LuckyRouletteItem(ModBlocks.LUCKY_ROULETTE.get(), new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, ModBlocks.TRADING_TERMINAL.getId(),
                () -> new BlockItem(ModBlocks.TRADING_TERMINAL.get(), new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, SCRATCH_CARD.getId(),
                () -> new ScratchCardItem(Items.EMERALD, new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, DIAMOND_SCRATCH_CARD.getId(),
                () -> new ScratchCardItem(Items.DIAMOND, new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, NETHERITE_SCRATCH_CARD.getId(),
                () -> new ScratchCardItem(Items.NETHERITE_SCRAP, new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, NETHER_STAR_SCRATCH_CARD.getId(),
                () -> new ScratchCardItem(Items.NETHER_STAR, new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, BIG_KETTLE.getId(), () -> new BigKettleItem(new Item.Properties().stacksTo(1)));
        event.register(Registries.ITEM, ModBlocks.ELECTRIC_AIR_COMPRESSOR.getId(),
                () -> new OxygenMachineItem(ModBlocks.ELECTRIC_AIR_COMPRESSOR.get(), new Item.Properties()));
        event.register(Registries.ITEM, ModBlocks.ELECTROLYTIC_OXYGEN_GENERATOR.getId(),
                () -> new OxygenMachineItem(ModBlocks.ELECTROLYTIC_OXYGEN_GENERATOR.get(), new Item.Properties()));
        event.register(Registries.ITEM, PRESSURE_GAUGE.getId(), () -> new DivingInstrumentItem(new Item.Properties().stacksTo(1)));
        event.register(Registries.ITEM, DIVING_COMPUTER.getId(), () -> new DivingInstrumentItem(new Item.Properties().stacksTo(1)));
        for (OxygenTankType type : OxygenTankType.values()) {
            event.register(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("waterworld", type.id()),
                    () -> new OxygenTankItem(type, new Item.Properties().stacksTo(1)));
        }
        event.register(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("waterworld", "manual_air_compressor"),
                () -> new ManualAirCompressorItem(new Item.Properties().stacksTo(1)));
        for (DivingSuitMaterial material : DivingSuitMaterial.values()) {
            for (ArmorItem.Type part : ArmorItem.Type.values()) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("waterworld", material.suit().id() + "_" + part.getName());
                event.register(Registries.ITEM, id, () -> new DivingSuitItem(material, part, new Item.Properties().stacksTo(1)));
            }
        }
        event.register(Registries.ITEM, ModBlocks.SEAWATER_FILTER.getId(),
                () -> new SeawaterFilterItem(ModBlocks.SEAWATER_FILTER.get(), new Item.Properties()));
        event.register(Registries.ITEM, ModBlocks.ELECTRIC_EEL_GENERATOR.getId(),
                () -> new ElectricEelGeneratorItem(ModBlocks.ELECTRIC_EEL_GENERATOR.get(), new Item.Properties()));
        event.register(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("waterworld", "fishing_box"),
                () -> new BlockItem(ModBlocks.FISHING_BOX.get(), new Item.Properties()));
        event.register(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("waterworld", "advanced_fishing_box"),
                () -> new BlockItem(ModBlocks.ADVANCED_FISHING_BOX.get(), new Item.Properties()));
        event.register(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("waterworld", "electric_eel"),
                () -> new Item(new Item.Properties().stacksTo(64).food(Foods.TROPICAL_FISH)));
        event.register(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("waterworld", "plastic"),
                () -> new Item(new Item.Properties().stacksTo(64)));
        for (String material : List.of("rubber", "raw_titanium", "titanium_ingot", "mineral_cluster",
                "titanium_alloy_ingot", "synthetic_fiber", "carbon_fiber", "circuit_board", "advanced_circuit_board")) {
            event.register(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("waterworld", material),
                    () -> new Item(new Item.Properties().stacksTo(64)));
        }
        event.register(Registries.ITEM, SCREW.getId(),
                () -> new Item(new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, SCRAP_IRON.getId(),
                () -> new Item(new Item.Properties().stacksTo(64)));
        event.register(Registries.ITEM, RECYCLING_HAMMER.getId(),
                () -> new Item(new Item.Properties().stacksTo(1)));
        event.register(Registries.ITEM, ModBlocks.RECYCLING_STATION.getId(),
                () -> new RecyclingStationItem(ModBlocks.RECYCLING_STATION.get(), new Item.Properties()));
    }
}
