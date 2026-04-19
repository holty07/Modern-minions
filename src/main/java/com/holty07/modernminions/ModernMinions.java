package com.holty07.modernminions;

import com.holty07.modernminions.config.ModConfig;
import com.holty07.modernminions.entity.MinionEntity;
import com.holty07.modernminions.entity.ModEntities;
import com.holty07.modernminions.item.ModItems;
import com.holty07.modernminions.network.SummonMinionPayload;
import com.holty07.modernminions.network.SummonMinionPayloadHandler;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

@Mod(ModernMinions.MODID)
public class ModernMinions {

    public static final String MODID = "modernminions";
    private static final Logger LOGGER = LogUtils.getLogger();

    public ModernMinions(IEventBus modEventBus, ModContainer modContainer) {
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);

        modEventBus.addListener(this::registerPayloads);
        modEventBus.addListener(this::registerAttributes);

        modContainer.registerConfig(Type.SERVER, ModConfig.SPEC);

        LOGGER.info("Modern Minions initialized!");
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                SummonMinionPayload.TYPE,
                SummonMinionPayload.STREAM_CODEC,
                SummonMinionPayloadHandler::handle
        );
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.MINION.get(), MinionEntity.createAttributes().build());
    }
}
