package com.example.seraph.mixin;

import com.example.seraph.SkyCrackRenderer;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    /**
     * Конец отрисовки неба: после него рисуются блоки и закрывают трещины.
     * Сигнатура указана полностью: в WorldRenderer есть ещё статический метод с именем renderSky.
     */
    @Inject(method = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V",
            at = @At("RETURN"))
    private void seraph$skyCracks(CallbackInfo ci) {
        SkyCrackRenderer.render();
    }
}
