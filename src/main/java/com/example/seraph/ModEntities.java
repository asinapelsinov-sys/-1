package com.example.seraph;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEntities {
    public static final EntityType<CrossEntity> CROSS = Registry.register(
        Registries.ENTITY_TYPE,
        new Identifier("seraphmodel", "cross"),
        EntityType.Builder.<CrossEntity>create(CrossEntity::new, SpawnGroup.MISC)
            .setDimensions(1.8f, 3.7f)
            .maxTrackingRange(10)
            .makeFireImmune()
            .build("cross")
    );

    private ModEntities() {}

    /** Вызов нужен, чтобы сработала регистрация в статическом инициализаторе. */
    public static void init() {}
}
