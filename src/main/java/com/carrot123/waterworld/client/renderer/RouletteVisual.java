package com.carrot123.waterworld.client.renderer;

import com.carrot123.waterworld.blockentity.LuckyRouletteBlockEntity;
import com.carrot123.waterworld.roulette.RouletteRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public record RouletteVisual(float wheelAngle, float ballAngle, float radius) {
    public static final ResourceLocation WHEEL = ResourceLocation.fromNamespaceAndPath(
            "waterworld", "textures/block/lucky_roulette_wheel.png");
    public static final ResourceLocation BALL = ResourceLocation.fromNamespaceAndPath(
            "waterworld", "textures/block/lucky_roulette_ball.png");
    private static final float POCKET_ANGLE = 360.0F / RouletteRules.POCKETS;
    private static final float OUTER_RADIUS = 0.94F;
    private static final float POCKET_RADIUS = 0.73F;

    public static RouletteVisual sample(LuckyRouletteBlockEntity core, float partialTick) {
        int last = core == null ? -1 : core.lastPocket();
        float startAngle = Math.max(last, 0) * POCKET_ANGLE;
        float startRadius = last < 0 ? OUTER_RADIUS : POCKET_RADIUS;
        if (core == null || core.animationPocket() < 0) {
            return new RouletteVisual(0, startAngle, startRadius);
        }
        float progress = Mth.clamp(core.elapsed(partialTick) / RouletteRules.SPIN_TICKS, 0.0F, 1.0F);
        float inverse = 1.0F - progress;
        float wheelProgress = 1.0F - inverse * inverse * inverse;
        float ballProgress = 1.0F - inverse * inverse * inverse * inverse;
        float targetAngle = core.animationPocket() * POCKET_ANGLE;
        float travel = (startAngle - targetAngle + 360.0F) % 360.0F + 6 * 360.0F;
        float radius = Mth.lerp(smooth(progress / 0.18F), startRadius, OUTER_RADIUS);
        radius = Mth.lerp(smooth((progress - 0.60F) / 0.40F), radius, POCKET_RADIUS);
        return new RouletteVisual(4 * 360.0F * wheelProgress, startAngle - travel * ballProgress, radius);
    }

    private static float smooth(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    public float ballX(float scale) {
        return Mth.sin(ballAngle * Mth.DEG_TO_RAD) * radius * scale;
    }

    public float ballZ(float scale) {
        return -Mth.cos(ballAngle * Mth.DEG_TO_RAD) * radius * scale;
    }
}
