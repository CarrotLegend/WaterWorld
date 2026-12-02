package com.carrot123.waterworld.client.model;

import com.carrot123.waterworld.item.armor.DivingSuitItem;
import com.carrot123.waterworld.pressure.DivingSuitType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class DivingSuitModel extends GeoModel<DivingSuitItem> {
    private static final ResourceLocation ANIMATIONS = resource("animations/diving_suit.animation.json");
    private final ResourceLocation geometry;
    private final ResourceLocation texture;

    public DivingSuitModel(DivingSuitType suit) {
        geometry = resource("geo/" + suit.id() + ".geo.json");
        texture = resource("textures/armor/" + suit.id() + ".png");
    }

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath("waterworld", path);
    }

    @Override
    public ResourceLocation getModelResource(DivingSuitItem item) {
        return geometry;
    }

    @Override
    public ResourceLocation getTextureResource(DivingSuitItem item) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(DivingSuitItem item) {
        return ANIMATIONS;
    }
}
