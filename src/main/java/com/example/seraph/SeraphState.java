package com.example.seraph;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Клиентское состояние: у каких игроков (по UUID) сейчас включена модель серафима. */
public final class SeraphState {
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();

    private SeraphState() {}

    public static boolean isActive(UUID id) { return ACTIVE.contains(id); }

    public static void set(UUID id, boolean on) {
        if (on) ACTIVE.add(id); else ACTIVE.remove(id);
    }

    public static void clear() { ACTIVE.clear(); }
}
