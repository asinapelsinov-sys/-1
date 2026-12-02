package com.example.seraph;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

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

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SeraphState.clear());
    }
}
