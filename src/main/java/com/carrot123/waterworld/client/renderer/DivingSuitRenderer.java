package com.carrot123.waterworld.client.renderer;

import com.carrot123.waterworld.client.model.DivingSuitModel;
import com.carrot123.waterworld.item.armor.DivingSuitItem;
import com.carrot123.waterworld.pressure.DivingSuitType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EquipmentSlot;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class DivingSuitRenderer extends GeoArmorRenderer<DivingSuitItem> {
    private static final int VISOR_CUBE_INDEX = 0;
    private boolean visorPass;

    public DivingSuitRenderer(DivingSuitType suit) {
        super(new DivingSuitModel(suit));
        addRenderLayer(new VisorLayer());
    }

    @Override
    protected void applyBaseTransformations(HumanoidModel<?> baseModel) {
        super.applyBaseTransformations(baseModel);
        alignArmPivot(rightArm, 5.0F);
        alignArmPivot(leftArm, -5.0F);
    }

    private static void alignArmPivot(GeoBone arm, float vanillaPivotX) {
        if (arm == null || arm.getPivotX() == vanillaPivotX) {
            return;
        }
        float deltaX = vanillaPivotX - arm.getPivotX();
        Vector3f rotated = new Vector3f(deltaX, 0.0F, 0.0F).rotate(
                new Quaternionf().rotationZYX(arm.getRotZ(), arm.getRotY(), arm.getRotX()));
        arm.updatePosition(arm.getPosX() - deltaX + rotated.x, arm.getPosY() - rotated.y, arm.getPosZ() - rotated.z);
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight,
                                  int packedOverlay, float red, float green, float blue, float alpha) {
        if (bone.isHidden()) {
            return;
        }
        if (bone != head) {
            if (!visorPass) {
                super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            }
            return;
        }
        var cubes = bone.getCubes();
        for (int index = 0; index < cubes.size(); index++) {
            if ((index == VISOR_CUBE_INDEX) == visorPass) {
                poseStack.pushPose();
                renderCube(poseStack, cubes.get(index), buffer, packedLight, packedOverlay, red, green, blue, alpha);
                poseStack.popPose();
            }
        }
    }

    private final class VisorLayer extends GeoRenderLayer<DivingSuitItem> {
        private VisorLayer() {
            super(DivingSuitRenderer.this);
        }

        @Override
        public void render(PoseStack poseStack, DivingSuitItem item, BakedGeoModel model, RenderType baseType,
                           MultiBufferSource buffers, VertexConsumer baseBuffer, float partialTick,
                           int packedLight, int packedOverlay) {
            if (getCurrentSlot() != EquipmentSlot.HEAD || head == null || head.isHidden()) {
                return;
            }
            RenderType translucent = RenderType.entityTranslucent(getTextureLocation(item));
            visorPass = true;
            try {
                reRender(model, poseStack, buffers, item, translucent, buffers.getBuffer(translucent),
                        partialTick, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
            } finally {
                visorPass = false;
            }
        }
    }
}
