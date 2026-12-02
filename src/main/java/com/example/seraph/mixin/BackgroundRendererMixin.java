package com.example.seraph.mixin;

import com.example.seraph.SkyState;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Красит туман (и цвет очистки кадра) в бледно-жёлтый, чтобы горизонт не оставался голубым. */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @Shadow private static float red;
    @Shadow private static float green;
    @Shadow private static float blue;

    @Inject(method = "render", at = @At("TAIL"))
    private static void seraph$fog(Camera camera, float tickDelta, ClientWorld world, int viewDistance,
                                   float skyDarkness, CallbackInfo ci) {
        float t = SkyState.tint;
        if (t <= 0.001f || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        red = MathHelper.lerp(t, red, (float) SkyState.SKY_R);
        green = MathHelper.lerp(t, green, (float) SkyState.SKY_G);
        blue = MathHelper.lerp(t, blue, (float) SkyState.SKY_B);
        RenderSystem.clearColor(red, green, blue, 0.0f);
        RenderSystem.setShaderFogColor(red, green, blue);
    }
}
