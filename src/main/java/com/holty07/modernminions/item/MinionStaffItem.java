package com.holty07.modernminions.item;

import com.holty07.modernminions.entity.MinionEntity;
import com.holty07.modernminions.entity.MinionMode;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public class MinionStaffItem extends Item {

    public MinionStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide()) {
            ServerLevel serverLevel = (ServerLevel) level;
            UUID playerUUID = player.getUUID();

            List<MinionEntity> minions = serverLevel.getEntitiesOfClass(
                    MinionEntity.class,
                    player.getBoundingBox().inflate(256, 64, 256),
                    e -> e.getOwnerUUID().map(playerUUID::equals).orElse(false));

            if (minions.isEmpty()) {
                player.displayClientMessage(
                        Component.translatable("message.modernminions.no_minions"), true);
                return InteractionResultHolder.fail(stack);
            }

            MinionMode current = minions.get(0).getMode();
            MinionMode[] modes = MinionMode.values();
            MinionMode next = modes[(current.ordinal() + 1) % modes.length];

            for (MinionEntity minion : minions) {
                minion.setMode(next);
            }

            player.displayClientMessage(
                    Component.translatable("message.modernminions.mode_changed",
                            Component.translatable(next.getTranslationKey())),
                    true);
        }

        return InteractionResultHolder.success(stack);
    }
}
