package com.example.seraph;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Серверная (общая) часть: команды /seraph и /credits + рассылка клиентам. */
public class SeraphMod implements ModInitializer {
    public static final Identifier SYNC = new Identifier("seraphmodel", "sync");
    public static final Identifier CREDITS = new Identifier("seraphmodel", "credits");
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("seraph")
                .executes(ctx -> set(ctx.getSource(), null))
                .then(CommandManager.literal("on").executes(ctx -> set(ctx.getSource(), true)))
                .then(CommandManager.literal("off").executes(ctx -> set(ctx.getSource(), false)))
            );

            // /credits      - титры только вам
            // /credits all  - титры всем игрокам на сервере (нужен уровень доступа 2, т.е. оператор)
            dispatcher.register(CommandManager.literal("credits")
                .executes(ctx -> credits(ctx.getSource(), false))
                .then(CommandManager.literal("all")
                    .requires(src -> src.hasPermissionLevel(2))
                    .executes(ctx -> credits(ctx.getSource(), true)))
            );
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            for (UUID id : ACTIVE) send(handler.player, id, true);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            if (ACTIVE.remove(id)) broadcast(server, id, false);
        });
    }

    private static int set(ServerCommandSource source, Boolean value) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        UUID id = player.getUuid();
        boolean now = value != null ? value : !ACTIVE.contains(id);
        if (now) ACTIVE.add(id); else ACTIVE.remove(id);
        broadcast(source.getServer(), id, now);
        source.sendFeedback(() -> Text.literal(now
            ? "Вы превратились в серафима. Вас видят все игроки с модом."
            : "Обычная модель игрока возвращена."), false);
        return 1;
    }

    private static int credits(ServerCommandSource source, boolean all) throws CommandSyntaxException {
        int sent = 0;
        if (all) {
            for (ServerPlayerEntity p : source.getServer().getPlayerManager().getPlayerList()) {
                if (sendCredits(p)) sent++;
            }
        } else if (sendCredits(source.getPlayerOrThrow())) {
            sent = 1;
        }
        final int count = sent;
        source.sendFeedback(() -> Text.literal(count > 0
            ? "Титры запущены (игроков: " + count + ")."
            : "Титры не запущены: у игрока нет мода Seraph Model."), all);
        return count;
    }

    private static boolean sendCredits(ServerPlayerEntity to) {
        if (!ServerPlayNetworking.canSend(to, CREDITS)) return false;
        ServerPlayNetworking.send(to, CREDITS, PacketByteBufs.create());
        return true;
    }

    private static void broadcast(MinecraftServer server, UUID id, boolean on) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) send(p, id, on);
    }

    private static void send(ServerPlayerEntity to, UUID id, boolean on) {
        if (!ServerPlayNetworking.canSend(to, SYNC)) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeUuid(id);
        buf.writeBoolean(on);
        ServerPlayNetworking.send(to, SYNC, buf);
    }
}
