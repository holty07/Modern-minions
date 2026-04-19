package com.holty07.modernminions.client;

import com.holty07.modernminions.ModernMinions;
import com.holty07.modernminions.network.SummonMinionPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = ModernMinions.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientGameEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        // Only process input when in-game with no screen open
        if (mc.player == null || mc.screen != null) return;

        while (KeyBindings.SUMMON_MINION.consumeClick()) {
            PacketDistributor.sendToServer(new SummonMinionPayload());
        }
    }
}
