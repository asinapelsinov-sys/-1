package com.example.seraph;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

import java.util.UUID;

public class SeraphClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SeraphMod.SYNC, (client, handler, buf, responseSender) -> {
            UUID id = buf.readUuid();
            boolean on = buf.readBoolean();
            client.execute(() -> SeraphState.set(id, on));
        });

        ClientPlayNetworking.registerGlobalReceiver(SeraphMod.CREDITS, (client, handler, buf, responseSender) ->
            client.execute(() -> client.setScreen(new CreditsScreen())));

        ClientPlayNetworking.registerGlobalReceiver(SeraphMod.SKY, (client, handler, buf, responseSender) -> {
            boolean on = buf.readBoolean();
            int seed = buf.readInt();
            boolean instant = buf.readBoolean();
            client.execute(() -> SkyState.set(on, seed, instant));
        });

        ClientPlayNetworking.registerGlobalReceiver(SeraphMod.WHITEOUT, (client, handler, buf, responseSender) -> {
            boolean on = buf.readBoolean();
            client.execute(() -> WhiteoutState.set(on));
        });

        ClientPlayNetworking.registerGlobalReceiver(SeraphMod.VIDEO, (client, handler, buf, responseSender) -> {
            boolean on = buf.readBoolean();
            client.execute(() -> VideoState.set(on));
        });

        EntityRendererRegistry.register(ModEntities.CROSS, CrossRenderer::new);
        HudRenderCallback.EVENT.register(VideoRenderer::render);
        HudRenderCallback.EVENT.register(WhiteoutState::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SkyState.tick();
            WhiteoutState.tick();
            VideoState.tick();
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            SeraphState.clear();
            SkyState.reset();
            WhiteoutState.reset();
            VideoState.reset();
        });
    }
}
