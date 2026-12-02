package com.carrot123.waterworld.client.renderer;

import com.carrot123.waterworld.block.LuckyRouletteBlock;
import com.carrot123.waterworld.blockentity.LuckyRouletteBlockEntity;
import com.carrot123.waterworld.registry.ModBlockEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waterworld", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LuckyRouletteRenderer implements BlockEntityRenderer<LuckyRouletteBlockEntity> {
    private static final float WHEEL_RADIUS = 0.75F;

    public LuckyRouletteRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.LUCKY_ROULETTE.get(), LuckyRouletteRenderer::new);
    }

    @Override
    public void render(LuckyRouletteBlockEntity core, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!core.isCore()) {
            return;
        }
        Direction facing = core.getBlockState().getValue(LuckyRouletteBlock.FACING);
        Direction across = facing.getClockWise();
        Direction back = facing.getOpposite();
        RouletteVisual visual = RouletteVisual.sample(core, partialTick);
        pose.pushPose();
        pose.translate(0.5F + 0.5F * (across.getStepX() + back.getStepX()), 0.887F,
                0.5F + 0.5F * (across.getStepZ() + back.getStepZ()));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-visual.wheelAngle()));
        quad(pose.last(), buffers.getBuffer(RenderType.entityCutout(RouletteVisual.WHEEL)), WHEEL_RADIUS, light, overlay);
        pose.popPose();

        pose.translate(visual.ballX(WHEEL_RADIUS), 0.033F, visual.ballZ(WHEEL_RADIUS));
        VertexConsumer ball = buffers.getBuffer(RenderType.entityCutoutNoCull(RouletteVisual.BALL));
        quad(pose.last(), ball, 0.038F, light, overlay);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        quad(pose.last(), ball, 0.038F, light, overlay);
        pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        quad(pose.last(), ball, 0.038F, light, overlay);
        pose.popPose();
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, float radius, int light, int overlay) {
        vertex(pose, buffer, -radius, -radius, 0, 0, light, overlay);
        vertex(pose, buffer, -radius, radius, 0, 1, light, overlay);
        vertex(pose, buffer, radius, radius, 1, 1, light, overlay);
        vertex(pose, buffer, radius, -radius, 1, 0, light, overlay);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float z, int u, int v,
                               int light, int overlay) {
        buffer.vertex(pose.pose(), x, 0, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(overlay).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
