package com.holty07.modernminions;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(ModernMinions.MODID)
public class ModernMinions {

    public static final String MODID = "modernminions";
    private static final Logger LOGGER = LogUtils.getLogger();

    public ModernMinions(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Modern Minions initialized!");
    }
}
