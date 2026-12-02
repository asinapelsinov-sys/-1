package com.example.seraph.mixin;

import com.example.seraph.SkyState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void seraph$skyColor(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Vec3d> cir) {
        float t = SkyState.tint;
        if (t > 0.001f) {
            cir.setReturnValue(SkyState.blend(cir.getReturnValue(), t, SkyState.SKY_R, SkyState.SKY_G, SkyState.SKY_B));
        }
    }

    @Inject(method = "getCloudsColor", at = @At("RETURN"), cancellable = true)
    private void seraph$cloudsColor(float tickDelta, CallbackInfoReturnable<Vec3d> cir) {
        float t = SkyState.tint;
        if (t > 0.001f) {
            cir.setReturnValue(SkyState.blend(cir.getReturnValue(), t, SkyState.CLOUD_R, SkyState.CLOUD_G, SkyState.CLOUD_B));
        }
    }
}
