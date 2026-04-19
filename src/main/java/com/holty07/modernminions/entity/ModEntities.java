package com.holty07.modernminions.entity;

import com.holty07.modernminions.ModernMinions;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ModernMinions.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<MinionEntity>> MINION =
            ENTITY_TYPES.register("minion", key -> EntityType.Builder
                    .<MinionEntity>of(MinionEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.8f)
                    .build(key));
}
