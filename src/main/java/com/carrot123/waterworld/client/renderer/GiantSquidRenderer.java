package com.carrot123.waterworld.client.renderer;

import com.carrot123.waterworld.entity.GiantSquidEntity;
import com.carrot123.waterworld.registry.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.SquidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GiantSquidRenderer extends MobRenderer<GiantSquidEntity, SquidModel<GiantSquidEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/squid/squid.png");

    public GiantSquidRenderer(EntityRendererProvider.Context context) {
        super(context, new SquidModel<>(context.bakeLayer(ModelLayers.SQUID)), 1.4F);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GIANT_SQUID.get(), GiantSquidRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(GiantSquidEntity squid) {
        return TEXTURE;
    }

    @Override
    protected void scale(GiantSquidEntity squid, PoseStack pose, float partialTick) {
        pose.scale(2.0F, 2.0F, 2.0F);
    }

    @Override
    protected void setupRotations(GiantSquidEntity squid, PoseStack pose, float bob, float yaw, float partialTick) {
        super.setupRotations(squid, pose, bob, yaw, partialTick);
        float pitch = Mth.lerp(partialTick, squid.xRotO, squid.getXRot());
        pose.translate(0.0F, 0.8F, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F - pitch));
        pose.translate(0.0F, -0.8F, 0.0F);
    }

    @Override
    protected float getBob(GiantSquidEntity squid, float partialTick) {
        float phase = ((squid.tickCount + partialTick) * 0.15F) % Mth.TWO_PI;
        if (!squid.isInWaterOrBubble()) {
            return Mth.abs(Mth.sin(phase)) * Mth.PI * 0.25F;
        }
        if (phase >= Mth.PI) {
            return 0.0F;
        }
        float progress = phase / Mth.PI;
        return Mth.sin(progress * progress * Mth.PI) * Mth.PI * 0.25F;
    }
}
