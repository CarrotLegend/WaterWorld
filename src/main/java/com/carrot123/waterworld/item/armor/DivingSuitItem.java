package com.carrot123.waterworld.item.armor;

import com.carrot123.waterworld.client.renderer.DivingSuitClientExtensions;
import com.carrot123.waterworld.pressure.DivingSuitType;
import com.carrot123.waterworld.menu.OxygenTankMenu;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class DivingSuitItem extends ArmorItem implements GeoItem {
    private static final String TOOLTIP = "tooltip.waterworld.diving_suit.";
    private final DivingSuitMaterial material;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public DivingSuitItem(DivingSuitMaterial material, Type type, Properties properties) {
        super(material, type, properties);
        this.material = material;
    }

    public DivingSuitType suit() {
        return material.suit();
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new DivingSuitClientExtensions());
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack stack, Player player) {
        return !(player.containerMenu instanceof OxygenTankMenu menu && menu.locks(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        DivingSuitType suit = suit();
        tooltip.add(Component.translatable(TOOLTIP + "set_bonus").withStyle(ChatFormatting.AQUA));
        tooltip.add(line("max_pressure", "pressure_value", suit.resistance()));
        tooltip.add(line("max_depth", "depth_value", suit.maxDepth()));
        tooltip.add(line("swim_speed", "swim_value", Math.round(suit.swimSpeed() * 100)));
        if (getType() == Type.CHESTPLATE) {
            tooltip.add(Component.translatable("tooltip.waterworld.diving_suit.oxygen_storage").withStyle(ChatFormatting.YELLOW));
        }
    }

    private static Component line(String label, String unit, Number value) {
        Component amount = Component.translatable(TOOLTIP + unit, value).withStyle(ChatFormatting.GREEN);
        return Component.translatable(TOOLTIP + label, amount).withStyle(ChatFormatting.GRAY);
    }
}
