package com.holty07.modernminions.network;

import com.holty07.modernminions.config.ModConfig;
import com.holty07.modernminions.entity.MinionEntity;
import com.holty07.modernminions.entity.ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public class SummonMinionPayloadHandler {

    public static void handle(SummonMinionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ServerLevel level = (ServerLevel) player.level();

            int maxMinions = ModConfig.MAX_MINIONS.get();
            UUID playerUUID = player.getUUID();

            // Count minions this player already has loaded in the world
            AABB searchBox = player.getBoundingBox().inflate(256, 64, 256);
            long activeMinions = level.getEntitiesOfClass(MinionEntity.class, searchBox,
                    e -> e.getOwnerUUID().map(playerUUID::equals).orElse(false)).size();

            if (activeMinions >= maxMinions) {
                player.sendSystemMessage(Component.translatable(
                        "message.modernminions.max_minions_reached", maxMinions));
                return;
            }

            // Spawn 2 blocks in front of the player at their feet
            Vec3 look = player.getLookAngle();
            double spawnX = player.getX() + look.x * 2;
            double spawnY = player.getY();
            double spawnZ = player.getZ() + look.z * 2;

            MinionEntity minion = new MinionEntity(ModEntities.MINION.get(), level);
            minion.setOwner(player);
            minion.moveTo(spawnX, spawnY, spawnZ, player.getYRot(), 0);
            level.addFreshEntity(minion);
        });
    }
}
