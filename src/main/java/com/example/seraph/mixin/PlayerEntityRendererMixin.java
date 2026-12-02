package com.example.seraph.mixin;

import com.example.seraph.SeraphRenderer;
import com.example.seraph.SeraphState;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin
        extends LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {

    // конструктор-заглушка (нужен только для компиляции, Mixin его не использует)
    protected PlayerEntityRendererMixin(EntityRendererFactory.Context ctx,
                                        PlayerEntityModel<AbstractClientPlayerEntity> model, float shadowRadius) {
        super(ctx, model, shadowRadius);
    }

    @Inject(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), cancellable = true)
    private void seraph$render(AbstractClientPlayerEntity player, float yaw, float tickDelta,
                               MatrixStack matrices, VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        if (!SeraphState.isActive(player.getUuid())) return;

        SeraphRenderer.render(player, tickDelta, matrices, vcp, light);

        if (this.hasLabel(player)) {
            this.renderLabelIfPresent(player, player.getDisplayName(), matrices, vcp, light);
        }
        ci.cancel();
    }
}
