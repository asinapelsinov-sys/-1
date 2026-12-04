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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Серверная (общая) часть: команды и рассылка состояния клиентам. */
public class SeraphMod implements ModInitializer {
    public static final Identifier SYNC = new Identifier("seraphmodel", "sync");
    public static final Identifier CREDITS = new Identifier("seraphmodel", "credits");
    public static final Identifier SKY = new Identifier("seraphmodel", "sky");
    public static final Identifier WHITEOUT = new Identifier("seraphmodel", "whiteout");
    public static final Identifier VIDEO = new Identifier("seraphmodel", "video");

    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();   // кто в модели серафима
    private static final Set<UUID> WHITE = ConcurrentHashMap.newKeySet();    // у кого включено белое затемнение
    private static final Set<UUID> VIDEO_ON = ConcurrentHashMap.newKeySet();   // у кого включено мини-видео
    private static boolean skyCracked = false;
    private static int skySeed = 0;

    @Override
    public void onInitialize() {
        ModEntities.init();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            // --- серафим ---
            dispatcher.register(CommandManager.literal("seraph")
                .executes(ctx -> set(ctx.getSource(), null))
                .then(CommandManager.literal("on").executes(ctx -> set(ctx.getSource(), true)))
                .then(CommandManager.literal("off").executes(ctx -> set(ctx.getSource(), false)))
            );

            // --- титры ---
            dispatcher.register(CommandManager.literal("credits")
                .executes(ctx -> credits(ctx.getSource(), false))
                .then(CommandManager.literal("all")
                    .requires(src -> src.hasPermissionLevel(2))
                    .executes(ctx -> credits(ctx.getSource(), true)))
            );

            // --- небо: /sky crack, /sky reset (всем игрокам, нужен оператор) ---
            dispatcher.register(CommandManager.literal("sky")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.literal("crack").executes(ctx -> sky(ctx.getSource(), true)))
                .then(CommandManager.literal("reset").executes(ctx -> sky(ctx.getSource(), false)))
            );

            // --- белое затемнение: /whiteout [on|off], /whiteout all on|off ---
            dispatcher.register(CommandManager.literal("whiteout")
                .executes(ctx -> whiteoutSelf(ctx.getSource(), null))
                .then(CommandManager.literal("on").executes(ctx -> whiteoutSelf(ctx.getSource(), true)))
                .then(CommandManager.literal("off").executes(ctx -> whiteoutSelf(ctx.getSource(), false)))
                .then(CommandManager.literal("all")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(CommandManager.literal("on").executes(ctx -> whiteoutAll(ctx.getSource(), true)))
                    .then(CommandManager.literal("off").executes(ctx -> whiteoutAll(ctx.getSource(), false))))
            );

            // --- мини-видео: /minivideo [on|off], /minivideo all on|off ---
            dispatcher.register(CommandManager.literal("minivideo")
                .executes(ctx -> videoSelf(ctx.getSource(), null))
                .then(CommandManager.literal("on").executes(ctx -> videoSelf(ctx.getSource(), true)))
                .then(CommandManager.literal("off").executes(ctx -> videoSelf(ctx.getSource(), false)))
                .then(CommandManager.literal("all")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(CommandManager.literal("on").executes(ctx -> videoAll(ctx.getSource(), true)))
                    .then(CommandManager.literal("off").executes(ctx -> videoAll(ctx.getSource(), false))))
            );

            // --- крест: /cross, /cross remove ---
            dispatcher.register(CommandManager.literal("cross")
                .requires(src -> src.hasPermissionLevel(2))
                .executes(ctx -> spawnCross(ctx.getSource()))
                .then(CommandManager.literal("remove").executes(ctx -> removeCrosses(ctx.getSource())))
            );
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            for (UUID id : ACTIVE) send(handler.player, id, true);
            if (skyCracked) sendSky(handler.player, true, skySeed, true); // без анимации
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            WHITE.remove(id);
            VIDEO_ON.remove(id);
            if (ACTIVE.remove(id)) broadcast(server, id, false);
        });
    }

    // ---------------- серафим ----------------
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

    // ---------------- титры ----------------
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

    // ---------------- небо ----------------
    private static int sky(ServerCommandSource source, boolean crack) {
        skyCracked = crack;
        if (crack) skySeed = new Random().nextInt();
        for (ServerPlayerEntity p : source.getServer().getPlayerManager().getPlayerList()) {
            sendSky(p, skyCracked, skySeed, false);
        }
        source.sendFeedback(() -> Text.literal(crack ? "Небо раскололось." : "Небо восстановлено."), true);
        return 1;
    }

    private static void sendSky(ServerPlayerEntity to, boolean on, int seed, boolean instant) {
        if (!ServerPlayNetworking.canSend(to, SKY)) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(on);
        buf.writeInt(seed);
        buf.writeBoolean(instant);
        ServerPlayNetworking.send(to, SKY, buf);
    }

    // ---------------- белое затемнение ----------------
    private static int whiteoutSelf(ServerCommandSource source, Boolean value) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        boolean now = value != null ? value : !WHITE.contains(player.getUuid());
        setWhite(player, now);
        source.sendFeedback(() -> Text.literal(now
            ? "Белое затемнение включено."
            : "Белое затемнение выключено."), false);
        return 1;
    }

    private static int whiteoutAll(ServerCommandSource source, boolean on) {
        int n = 0;
        for (ServerPlayerEntity p : source.getServer().getPlayerManager().getPlayerList()) {
            if (setWhite(p, on)) n++;
        }
        final int count = n;
        source.sendFeedback(() -> Text.literal((on ? "Белое затемнение включено" : "Белое затемнение выключено")
            + " (игроков: " + count + ")."), true);
        return count;
    }

    private static boolean setWhite(ServerPlayerEntity p, boolean on) {
        if (on) WHITE.add(p.getUuid()); else WHITE.remove(p.getUuid());
        if (!ServerPlayNetworking.canSend(p, WHITEOUT)) return false;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(on);
        ServerPlayNetworking.send(p, WHITEOUT, buf);
        return true;
    }

    // ---------------- мини-видео ----------------
    private static int videoSelf(ServerCommandSource source, Boolean value) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        boolean now = value != null ? value : !VIDEO_ON.contains(player.getUuid());
        setVideo(player, now);
        source.sendFeedback(() -> Text.literal(now ? "Мини-видео включено." : "Мини-видео выключено."), false);
        return 1;
    }

    private static int videoAll(ServerCommandSource source, boolean on) {
        int n = 0;
        for (ServerPlayerEntity p : source.getServer().getPlayerManager().getPlayerList()) {
            if (setVideo(p, on)) n++;
        }
        final int count = n;
        source.sendFeedback(() -> Text.literal((on ? "Мини-видео включено" : "Мини-видео выключено")
            + " (игроков: " + count + ")."), true);
        return count;
    }

    private static boolean setVideo(ServerPlayerEntity p, boolean on) {
        if (on) VIDEO_ON.add(p.getUuid()); else VIDEO_ON.remove(p.getUuid());
        if (!ServerPlayNetworking.canSend(p, VIDEO)) return false;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(on);
        ServerPlayNetworking.send(p, VIDEO, buf);
        return true;
    }

    // ---------------- крест ----------------
    private static int spawnCross(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();
        Vec3d pos = player.getPos().add(Vec3d.fromPolar(0f, player.getYaw()).multiply(4.0));
        CrossEntity cross = new CrossEntity(ModEntities.CROSS, world);
        // +180: фигура смотрит на игрока
        cross.refreshPositionAndAngles(pos.x, pos.y, pos.z, player.getYaw() + 180f, 0f);
        world.spawnEntity(cross);
        source.sendFeedback(() -> Text.literal("Крест установлен. Убрать: /cross remove"), false);
        return 1;
    }

    private static int removeCrosses(ServerCommandSource source) {
        ServerWorld world = source.getWorld();
        Box box = Box.of(source.getPosition(), 64.0, 64.0, 64.0);
        List<CrossEntity> list = world.getEntitiesByType(ModEntities.CROSS, box, e -> true);
        for (CrossEntity e : list) e.discard();
        final int count = list.size();
        source.sendFeedback(() -> Text.literal("Убрано крестов: " + count), false);
        return count;
    }
}
