package com.carrot123.waterworld.client.renderer;

import com.carrot123.waterworld.item.armor.DivingSuitItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class DivingSuitClientExtensions implements IClientItemExtensions {
    private DivingSuitRenderer renderer;

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot,
                                                  HumanoidModel<?> original) {
        if (renderer == null) {
            renderer = new DivingSuitRenderer(((DivingSuitItem) stack.getItem()).suit());
        }
        renderer.prepForRender(wearer, stack, slot, original);
        return renderer;
    }
}
